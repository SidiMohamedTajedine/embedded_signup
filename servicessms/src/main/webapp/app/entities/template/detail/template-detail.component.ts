import { Component, computed, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ITemplate, Template } from '../template.model';
import { TemplateService } from '../service/template.service';
import { NgClass, NgForOf, NgIf, NgSwitch, NgSwitchCase } from '@angular/common';
import { AccountService } from '../../../core/auth/account.service';
import { TemplateRendererComponent } from '../detailMessage/template-renderer.component';

@Component({
  selector: 'app-template-detail',
  templateUrl: './template-detail.component.html',
  imports: [NgIf, NgClass, NgForOf, NgSwitchCase, NgSwitch, TemplateRendererComponent],
  standalone: true,
})
export class TemplateDetailComponent implements OnInit {
  template?: ITemplate;
  showModal: boolean = false;
  selectedTemplateId: number | null = null;
  action: 'delete' | 'approve' | 'rejected' | null = null;
  maxCharactersPerMessage = 160;
  showActions: boolean = false;

  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  contentData!: {
    components: Array<{
      type: string;
      format?: string;
      text?: string;
      mediaUrl?: string;
      buttons?: any[];
      /* … */
    }>;
  };
  constructor(
    private route: ActivatedRoute,
    private templateService: TemplateService,
    private accountService: AccountService,
    private router: Router,
  ) {}

  ngOnInit(): void {
    const id = +this.route.snapshot.paramMap.get('id')!;
    this.selectedTemplateId = id;
    this.templateService.getTemplate(id).subscribe(data => {
      this.template = data;
      console.log('this.template', this.template);
      if (this.template.templateId) {
        if (this.template.content) {
          try {
            this.contentData = JSON.parse(this.template.content);
            console.log('this.contentData', this.contentData);
          } catch (e) {
            console.error('contenu JSON invalide', e);
          }
        }
      }
    });
  }
  get messageCount(): number {
    if (!this.template || this.template.characterCount === undefined) {
      return 0;
    }
    return Math.max(1, Math.ceil(this.template.characterCount / this.maxCharactersPerMessage));
  }

  goBack(): void {
    this.router.navigate(['/template']);
  }
  getTotalTextLength(): number {
    return (
      this.contentData?.components?.reduce((acc, component) => {
        return acc + (component?.text?.length || 0);
      }, 0) || 0
    );
  }

  editTemplate(): void {
    if (this.template && this.template.id) {
      this.router.navigate(['/template', this.template.id, 'edit']);
    }
  }
  deleteTemplate(id: number): void {
    this.selectedTemplateId = id;
    this.action = 'delete';
    this.showModal = true;
  }
  approveTemplate(template: ITemplate) {
    this.selectedTemplateId = template.id;
    this.action = 'approve';
    this.showModal = true;
  }
  rejectedTemplate(template: ITemplate) {
    this.selectedTemplateId = template.id;
    this.action = 'rejected';
    this.showModal = true;
  }
  confirmAction() {
    if (this.action === 'delete' && this.selectedTemplateId !== null) {
      this.templateService.deleteTemplate(this.selectedTemplateId).subscribe(() => {
        this.goBack();
      });
    } else if (this.action === 'approve' && this.selectedTemplateId !== null) {
      this.templateService.approveTemplate(this.selectedTemplateId).subscribe(
        updatedTemplate => {
          this.goBack();
        },
        error => {
          console.error("Erreur lors de l'approbation : ", error);
        },
      );
    } else if (this.action === 'rejected' && this.selectedTemplateId !== null) {
      this.templateService.rejectedTemplate(this.selectedTemplateId).subscribe(
        updatedTemplate => {
          this.goBack();
        },
        error => {
          console.error("Erreur lors de l'approbation : ", error);
        },
      );
    }
    this.resetModal();
  }
  cancelAction() {
    this.resetModal();
  }

  // Réinitialisation de la modale
  private resetModal() {
    this.showModal = false;
    this.action = null;
    this.selectedTemplateId = null;
  }
  exportTemplate(): void {
    if (!this.template) {
      return;
    }

    // Préparation des données à exporter
    const templateData = {
      name: this.template.name,
      content: this.template.content,
      expediteur: this.template.expediteur,
      status: this.template.approved ? 'Approuvé' : 'En attente',
      created_at: this.template.created_at || new Date().toLocaleDateString('fr-FR'),
      approved_at: this.template.approved ? this.template.approved_at || new Date().toLocaleDateString('fr-FR') : 'Non approuvé',
    };

    // Conversion en JSON
    const jsonData = JSON.stringify(templateData, null, 2);

    // Création d'un blob pour le téléchargement
    const blob = new Blob([jsonData], { type: 'application/json' });

    // Création d'un URL pour le blob
    const url = window.URL.createObjectURL(blob);

    // Création d'un lien temporaire pour le téléchargement
    const a = document.createElement('a');
    a.href = url;
    a.download = `template-${this.template.name.toLowerCase().replace(/\s+/g, '-')}.json`;

    // Simulation du clic pour déclencher le téléchargement
    document.body.appendChild(a);
    a.click();

    // Nettoyage
    window.URL.revokeObjectURL(url);
    document.body.removeChild(a);

    // Affichage d'un message de succès (si vous avez un service de notification)
    // this.notificationService.success('Export réussi', 'Le template a été exporté avec succès.');
  }
}
