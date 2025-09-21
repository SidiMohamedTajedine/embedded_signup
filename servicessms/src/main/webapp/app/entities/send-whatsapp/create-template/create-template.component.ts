import { CommonModule } from '@angular/common';
import { Component, inject, QueryList, ViewChild, ViewChildren } from '@angular/core';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { ButtonPayload, Template, TemplatePayload } from '../whatsapp.model';
import { WhatsappService } from '../service/whatsapp.service';
import { QuillEditorComponent } from 'ngx-quill';
import { ContactService, CustomField } from '../../contact/service/contact.service';
import { Router } from '@angular/router';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { ToastComponent } from '../../toast/toast.component';

@Component({
  selector: 'jhi-create-template',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule, QuillEditorComponent, ToastComponent],
  templateUrl: './create-template.component.html',
  styleUrl: './create-template.component.scss',
})
export class CreateTemplateComponent {
  @ViewChildren('editor') quillEditors!: QueryList<QuillEditorComponent>;
  protected contactService = inject(ContactService);
  template: TemplatePayload = {
    name: '',
    language: 'en_US',
    category: 'MARKETING',
    components: [
      { type: 'HEADER', format: 'TEXT', text: '', safeText: '' as SafeHtml | string },
      { type: 'BODY', text: '', safeText: '' as SafeHtml | string },
      { type: 'FOOTER', text: '', safeText: '' as SafeHtml | string },
      { type: 'BUTTONS', buttons: [], safeText: '' as SafeHtml | string },
    ],
  };
  @ViewChild('toast', { static: true }) toast!: ToastComponent;
  showFieldDialog: boolean = false;
  selectedField: string = '';
  selectedCustomField: CustomField | null = null;
  fieldMaxLength: number = 50; // Valeur par défaut
  fieldExample: string = '';
  loading = false;
  activeFieldTab: 'standard' | 'custom' = 'standard';
  errorMessage: string = '';
  currentEditorIndex = 1;
  customFields: Record<string, CustomField> = {};
  isNameValid = false;
  @ViewChild('quillEditor', { static: true }) quillEditorComp!: QuillEditorComponent;
  quillModules = {
    toolbar: [
      ['bold', 'italic', 'strike'], // Markdown supporté par Meta
      ['clean'], // Effacer le style
    ],
  };
  constructor(
    private whatsappService: WhatsappService,
    private router: Router,
    private sanitizer: DomSanitizer,
  ) {}

  getCustomFieldsArray(): { key: string; value: CustomField }[] {
    return Object.entries(this.customFields).map(([key, value]) => ({ key, value }));
  }

  // Ouvre le dialogue de configuration du champ
  openFieldDialog(field: string, customField: CustomField | null): void {
    this.selectedField = field;
    this.selectedCustomField = customField;
    this.fieldMaxLength = customField ? customField.maxLength : 50;
    this.fieldExample = this.getDefaultExample(field);
    this.showFieldDialog = true;
  }
  onNameChange(value: string): void {
    // autorise uniquement a–z, 0–9 et underscore, au moins un caractère
    const pattern = /^[a-z0-9_]+$/;
    this.isNameValid = pattern.test(value);
  }
  validateMetaCompliance(): boolean {
    // Vérifier que le template est conforme aux exigences de Meta
    const bodyText = this.template.components[1].text ?? '';

    // 1. Vérifier la longueur du message (max 1024 caractères pour WhatsApp)
    if (bodyText.length > 1024) {
      this.errorMessage = 'Le contenu du message dépasse la limite de 1024 caractères';
      return false;
    }

    // 2. Vérifier le formatage - Meta supporte uniquement le gras, l'italique et le barré
    // Rechercher des balises HTML non autorisées
    const unsupportedTags = /<(?!\/?(b|strong|i|em|del|s|strike)[>\s])([^>])+>/g;
    if (unsupportedTags.test(bodyText)) {
      this.errorMessage = 'Le message contient un formatage non supporté par Meta';
      return false;
    }

    // 3. Vérifier les variables dynamiques
    const variablesPattern = /{{[^{}]+}}/g;
    const matches = bodyText.match(variablesPattern) || [];

    // Vérifier que toutes les variables sont déclarées
    for (const match of matches) {
      const varName = match.replace(/{{|}}/g, '').trim();
      if (!this.customFields.hasOwnProperty(varName)) {
        this.errorMessage = `La variable "${varName}" n'est pas déclarée.`;
        return false;
      }
    }

    // 4. Vérifier les emojis - WhatsApp a une limite sur le nombre d'emojis
    const emojiPattern = /[\p{Emoji}]/gu;
    const emojisMatches = bodyText.match(emojiPattern) || [];
    if (emojisMatches.length > 20) {
      this.errorMessage = "Le message contient trop d'emojis (maximum 20)";
      return false;
    }

    this.errorMessage = '';
    return true;
  }
  // Fournit un exemple par défaut selon le type de champ
  getDefaultExample(field: string): string {
    const examples: Record<string, string> = {
      nom: 'Dupont',
      prenom: 'Jean',
      telephone: '41956236',
    };

    return examples[field] || 'Exemple';
  }

  // Placeholder pour le champ d'exemple
  getPlaceholderExample(field: string): string {
    return `Ex: ${this.getDefaultExample(field)}`;
  }

  // Insère le champ configuré dans l'éditeur
  insertConfiguredField(): void {
    const idx = this.currentEditorIndex;
    let placeholder: string;
    placeholder = `{{${this.selectedField}:${this.fieldExample}}}`;

    const editorComp = this.quillEditors.toArray()[idx];
    if (!editorComp) return;

    const quill = editorComp.quillEditor;
    const sel = quill.getSelection() || { index: quill.getLength(), length: 0 };
    quill.insertText(sel.index, placeholder);
    quill.setSelection(sel.index + placeholder.length);

    this.template.components[idx].text = quill.root.innerHTML;

    // Ferme le dialogue
    this.showFieldDialog = false;
  }

  goBack(): void {
    this.router.navigate(['/template']);
  }
  addButton(component: any) {
    component.buttons.push({
      type: 'QUICK_REPLY',
      text: '',
    });
  }
  onchangeHeader(index: number) {
    this.currentEditorIndex = index;
    this.errorMessage = '';
    const raw = this.template.components[index].text;
    this.template.components[index].safeText = this.sanitizer.bypassSecurityTrustHtml(raw || '');
  }

  saveTemplate() {
    if (!this.isNameValid) {
      this.errorMessage = '⛔ Nom du template est requis.';
      return;
    }
    const body = this.template.components.find(c => c.type === 'BODY');
    if (!body?.text?.trim()) {
      this.errorMessage = 'Le corps (BODY) est requis.';
      return;
    }

    // Validation métier
    this.validateMetaCompliance();

    // 2) Validation BODY - Optimisé
    if (body.text) {
      const raw = body.text;
      const varRegex = /\{\{.*?\}\}/g;

      if (varRegex.test(raw)) {
        // Préparation du texte en une seule opération
        const text = this.prepareBodyText(raw);

        // Compte les jetons (mots) - optimisé
        const tokenCount = this.countTokens(text);

        if (tokenCount < 3) {
          this.errorMessage =
            'Le corps doit contenir au moins 3 jetons (mots, chiffres ou caractères spéciaux) ' + 'autour de la variable.';
          return;
        }
      }
    }

    // Reset error message
    this.errorMessage = '';

    // 3) Construction du payload - optimisé
    const payload = this.buildTemplatePayload();

    // 4) Appel au backend
    this.loading = true;
    this.whatsappService.createTemplate(payload).subscribe({
      next: resp => {
        this.loading = false;
        console.log('Template créé', resp);

        this.toast.showToast('Template créé, avec status :' + resp.status, 'success');

        setTimeout(() => {
          this.router.navigate(['/template']);
        }, 500);
      },
      error: err => {
        this.loading = false;
        console.error(err);
        if (err.error.message == 'error.noconfig') {
          this.errorMessage = 'Erreur lors de la création du modèle : aucune configuration trouvée pour les accès méta.';
        } else {
          this.errorMessage = err.error?.error?.error_user_msg || 'Erreur création template';
        }
      },
    });
  }

  /**
   * Prépare le texte du body pour analyse
   */
  private prepareBodyText(raw: string): string {
    // 1) Supprime les balises HTML
    let text = raw.replace(/<[^>]+>/g, ' ');

    // 2) Décode les entités HTML (optimisé)
    const txt = document.createElement('textarea');
    txt.innerHTML = text;
    text = txt.value;

    // 3) Enlève les placeholders {{...}}
    return text.replace(/\{\{.*?\}\}/g, ' ');
  }

  /**
   * Compte les jetons (mots) dans le texte
   */
  private countTokens(text: string): number {
    // Plus efficace que de créer un tableau intermédiaire
    const matches = text.trim().match(/\S+/g);
    return matches ? matches.length : 0;
  }

  /**
   * Construit le payload pour l'API
   */
  private buildTemplatePayload() {
    return {
      name: this.template.name,
      language: this.template.language,
      category: this.template.category,
      components: this.template.components.filter(this.isValidComponent).map(this.formatComponent),
    };
  }

  /**
   * Vérifie si un composant est valide
   */
  private isValidComponent(c: any): boolean {
    switch (c.type) {
      case 'HEADER':
        return c.format === 'TEXT' ? !!c.text?.trim() : !!c.mediaUrl;
      case 'FOOTER':
        return !!c.text?.trim();
      case 'BUTTONS':
        return Array.isArray(c.buttons) && c.buttons.length > 0;
      default:
        return true;
    }
  }

  /**
   * Formate un composant pour l'API
   */
  private formatComponent(c: any): any {
    const out: any = { type: c.type };

    if (c.type === 'HEADER') {
      out.format = c.format;
      if (c.format === 'TEXT') {
        out.text = c.text!.trim();
      } else if (c.format === 'IMAGE' || c.format === 'VIDEO') {
        out.mediaUrl = c.mediaUrl;
      } else if (c.format === 'DOCUMENT') {
        out.mediaUrl = c.mediaUrl;
        out.documentName = c.documentName;
      }
    }

    if (c.type === 'BODY' || c.type === 'FOOTER') {
      out.text = c.text!.trim();
    }

    if (c.type === 'BUTTONS') {
      out.buttons = c.buttons!.map((b: ButtonPayload) => ({
        type: b.type,
        text: b.text,
        ...(b.url ? { url: b.url } : {}),
        ...(b.phoneNumber ? { phone_number: b.phoneNumber } : {}),
      }));
    }

    return out;
  }

  onHeaderMediaSelect(event: Event, comp: any) {
    const input = event.target as HTMLInputElement;
    if (!input.files?.length) return;
    const file = input.files[0];
    const reader = new FileReader();
    reader.onload = () => {
      comp.mediaUrl = reader.result as string; // data:image/png;base64,…
    };
    reader.readAsDataURL(file);
  }

  removeButton(component: any, buttonIndex: number): void {
    if (component.buttons && component.buttons.length > buttonIndex) {
      // Remove the button at the specified index
      component.buttons.splice(buttonIndex, 1);
      console.log(`Button at index ${buttonIndex} removed`);
    }
  }
}
