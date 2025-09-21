import { Component, computed, ElementRef, HostListener, inject, Input, OnInit, ViewChild } from '@angular/core';
import { HttpResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import { finalize, map } from 'rxjs/operators';

import SharedModule from 'app/shared/shared.module';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { IExtendedUser } from 'app/entities/extended-user/extended-user.model';
import { ExtendedUserService } from 'app/entities/extended-user/service/extended-user.service';
import { IContact } from 'app/entities/contact/contact.model';
import { ContactService } from 'app/entities/contact/service/contact.service';
import { IGroupe } from 'app/entities/groupe/groupe.model';
import { GroupeService } from 'app/entities/groupe/service/groupe.service';
import { IReferentiel } from 'app/entities/referentiel/referentiel.model';
import { ReferentielService } from 'app/entities/referentiel/service/referentiel.service';
import { SendSmsService } from '../service/send-sms.service';
import { ISendSms, MessageType } from '../send-sms.model';
import { SendSmsFormService, SendSmsFormGroup } from './send-sms-form.service';
import { ITemplate } from '../../template/template.model';
import { PageTemplate, TemplateService } from '../../template/service/template.service';
import { AccountService } from '../../../core/auth/account.service';
import { TemplateRendererComponent } from '../../template/detailMessage/template-renderer.component';

@Component({
  standalone: true,
  selector: 'jhi-send-sms-update',
  templateUrl: './send-sms-update.component.html',
  imports: [SharedModule, FormsModule, ReactiveFormsModule, TemplateRendererComponent],
})
export class SendSmsUpdateComponent implements OnInit {
  @ViewChild('searchInput') searchInput!: ElementRef;
  @ViewChild('dropdownContainer') dropdownContainer!: ElementRef;

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    const clickedInsideDropdown = this.dropdownContainer?.nativeElement.contains(target);
    const clickedInsideInput = this.searchInput?.nativeElement.contains(target);

    if (this.templateDropdownOpen && !clickedInsideDropdown && !clickedInsideInput) {
      this.templateDropdownOpen = false;
    }
    if (!this.dropdownContainer?.nativeElement.contains(target)) {
      this.dropdownOpen = false;
      this.groupeDropdownOpen = false;
    }
  }
  @Input() isWhatsapp: boolean = false;
  isSaving = false;
  template!: ITemplate;
  sendSms: ISendSms | null = null;
  extendedUsersSharedCollection: IExtendedUser[] = [];
  contactsSharedCollection: IContact[] = [];
  groupesSharedCollection: IGroupe[] = [];
  referentielsSharedCollection: IReferentiel[] = [];
  templates: ITemplate[] = [];
  searchTemplateTerm: string = '';
  remainingCharacters = 0;
  templateDropdownOpen: boolean = false;
  selecetdTemplate = false;
  loadingTemplates: boolean = false;
  currentTemplatePage: number = 1;
  hasMoreTemplates: boolean = true;
  itemsPerPage: number = 10;
  isBulkSelected = false;
  messageError = '';
  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  maxCharactersPerMessage: number = 160;
  searchTerm = '';
  page = 0;
  pageSize = 30;
  isLoading = false;
  hasMore = true;
  dropdownOpen = false;
  selectedContact: IContact | null = null;
  selectedGroupe: IGroupe | null = null;
  groupeDropdownOpen = false;
  groupePage = 0;
  isGroupeLoading = false;
  groupeHasMore = true;
  searchGroupeTerm = '';
  selectedContactId!: number;
  selectedGroupeId!: number;
  currentPage = 0;
  protected router = inject(Router);
  protected sendSmsService = inject(SendSmsService);
  protected sendSmsFormService = inject(SendSmsFormService);
  protected extendedUserService = inject(ExtendedUserService);
  protected contactService = inject(ContactService);
  protected groupeService = inject(GroupeService);
  protected referentielService = inject(ReferentielService);
  protected activatedRoute = inject(ActivatedRoute);
  protected templateService = inject(TemplateService);
  // eslint-disable-next-line @typescript-eslint/member-ordering
  editForm: SendSmsFormGroup = this.sendSmsFormService.createSendSmsFormGroup();
  constructor(private accountService: AccountService) {}
  compareExtendedUser = (o1: IExtendedUser | null, o2: IExtendedUser | null): boolean =>
    this.extendedUserService.compareExtendedUser(o1, o2);

  compareContact = (o1: IContact | null, o2: IContact | null): boolean => this.contactService.compareContact(o1, o2);

  compareGroupe = (o1: IGroupe | null, o2: IGroupe | null): boolean => this.groupeService.compareGroupe(o1, o2);

  compareReferentiel = (o1: IReferentiel | null, o2: IReferentiel | null): boolean => this.referentielService.compareReferentiel(o1, o2);

  ngOnInit(): void {
    this.loadTemplates();
    this.activatedRoute.data.subscribe(({ sendSms }) => {
      this.sendSms = sendSms;
      if (sendSms) {
        this.updateForm(sendSms);
      }

      this.loadRelationshipsOptions();
    });
  }

  openInNewTab(entityType: 'groupe' | 'contact' | 'template', entityId: number | null): void {
    const token = sessionStorage.getItem('jhi-authenticationToken');

    if (token && entityId) {
      const url = `/${entityType}/${entityId}/view`;
      const newWindow = window.open(url, '_blank');

      if (newWindow) {
        newWindow.addEventListener('load', () => {
          try {
            newWindow.sessionStorage.setItem('authenticationToken', token);
          } catch (error) {
            console.error('Impossible d’écrire dans le sessionStorage du nouvel onglet', error);
          }
        });
      } else {
        console.error('Impossible d’ouvrir le nouvel onglet');
      }
    } else {
      console.error('Token ou ID manquant');
    }
  }

  loadTemplates(): void {
    this.loadingTemplates = true;
    this.templates = [];
    const backendPage = this.currentTemplatePage - 1;
    let varIsWtssap = false;
    console.log(varIsWtssap);
    if (this.isWhatsapp) {
      varIsWtssap = true;
    }
    console.log(varIsWtssap);
    this.templateService.getAllTemplates(backendPage, this.itemsPerPage, this.searchTemplateTerm, varIsWtssap).subscribe(
      (pageResponse: PageTemplate) => {
        this.templates = [...this.templates, ...pageResponse.content];
        console.log('this.templates', this.templates);
        this.templates.sort((a, b) => {
          const dateA = a.created_at ? new Date(a.created_at).getTime() : 0;
          const dateB = b.created_at ? new Date(b.created_at).getTime() : 0;
          return dateB - dateA;
        });

        this.hasMoreTemplates = pageResponse.number + 1 < pageResponse.totalPages;

        this.loadingTemplates = false;
      },
      error => {
        console.error('Erreur lors du chargement des templates :', error);
        this.loadingTemplates = false;
      },
    );
  }
  onTypeChange(): void {
    const value = this.editForm.get('isbulk')?.value;
    this.isBulkSelected = value?.toString() === 'true';
    console.log('this.isBulkSelected', this.isBulkSelected);
  }

  previousState(): void {
    window.history.back();
  }

  save(): void {
    if (!this.editForm.valid) {
      this.editForm.markAllAsTouched();
      this.messageError = 'Veuillez remplir tous les champs obligatoires.';
      this.isSaving = false;
      return;
    }

    this.isSaving = true;
    if (this.isWhatsapp) {
      this.editForm.get('type')?.setValue(MessageType.WHATSAPP);
    } else {
      this.editForm.get('type')?.setValue(MessageType.SMS);
    }

    const sendSms = this.sendSmsFormService.getSendSms(this.editForm);

    console.log('sendSms', sendSms);
    if (sendSms.id !== null) {
      this.subscribeToSaveResponse(this.sendSmsService.update(sendSms));
    } else {
      this.subscribeToSaveResponse(this.sendSmsService.create(sendSms));
    }
  }
  openTemplateDropdown(): void {
    this.templateDropdownOpen = true;
    if (this.templates.length === 0) {
      this.loadTemplates();
    }
  }

  // 🚀 Recherche dans les templates
  onTemplateSearch(): void {
    this.currentTemplatePage = 1;
    this.templates = [];
    this.hasMoreTemplates = true;
    this.loadTemplates();
  }

  // 🚀 Sélectionne un template
  selectTemplate(template: ITemplate): void {
    this.editForm.patchValue({
      template_id: template.id,
      msgdata: template.content,
      sender: template.expediteur,
    });
    this.template = template;
    this.remainingCharacters = template.content.length ?? 0;
    this.selecetdTemplate = true;
    this.editForm.get('characterCount')?.setValue(this.remainingCharacters, { emitEvent: false });
    this.searchTemplateTerm = template.name;
    this.templateDropdownOpen = false;
  }
  onRefresh() {
    this.templateService.refreshStatuses().subscribe(() => this.loadTemplates());
  }
  // 🚀 Charger plus de templates
  loadMoreTemplates(): void {
    this.currentTemplatePage++;
    this.loadTemplates();
  }

  openDropdown() {
    this.dropdownOpen = true;
    if (this.contactsSharedCollection.length === 0) {
      this.loadContacts();
    }
  }

  onSearchChange(term: string) {
    this.page = 0;
    this.contactsSharedCollection = [];
    this.hasMore = true;
    this.loadContacts(term);
  }

  onScroll(event: Event) {
    const el = event.target as HTMLElement;
    if (el.scrollTop + el.clientHeight >= el.scrollHeight - 20 && this.hasMore && !this.isLoading) {
      this.page++;
      this.loadContacts(this.searchTerm, this.page);
    }
  }

  loadContacts(search: string = '', page: number = 0) {
    this.isLoading = true;
    this.contactService
      .query({ search, page, size: 20 })
      .pipe(map((res: HttpResponse<IContact[]>) => res.body ?? []))
      .subscribe(contacts => {
        if (page === 0) this.contactsSharedCollection = contacts;
        else this.contactsSharedCollection = [...this.contactsSharedCollection, ...contacts];
        this.hasMore = contacts.length === 20;
        this.isLoading = false;
      });
  }

  selectContact(contact: IContact) {
    this.selectedContact = contact;
    this.dropdownOpen = false;
    this.editForm.get('destinateur')?.setValue(contact);
  }

  clearSelectedContact() {
    this.selectedContact = null;
    this.editForm.get('destinateur')?.setValue(null);
    this.openDropdown();
  }

  loadMore(event: MouseEvent) {
    event.stopPropagation();
    this.page++;
    this.loadContacts(this.searchTerm, this.page);
  }

  loadGroupes(search: string = '', page: number = 0) {
    this.isGroupeLoading = true;
    this.groupeService
      .query({ search, page, size: 20 })
      .pipe(map((res: HttpResponse<IGroupe[]>) => res.body ?? []))
      .subscribe(groupes => {
        if (page === 0) this.groupesSharedCollection = groupes;
        else this.groupesSharedCollection = [...this.groupesSharedCollection, ...groupes];
        this.groupeHasMore = groupes.length === 20;
        this.isGroupeLoading = false;
      });
  }
  selectGroupe(groupe: IGroupe) {
    this.selectedGroupe = groupe;
    this.selectedGroupeId = groupe.id;
    this.groupeDropdownOpen = false;
    this.editForm.get('destinataires')?.setValue(groupe);
  }

  clearSelectedGroupe() {
    this.selectedGroupe = null;
    this.editForm.get('destinataires')?.setValue(null);
    this.openGroupeDropdown();
  }

  loadMoreGroupes(event: MouseEvent) {
    event.stopPropagation();
    this.groupePage++;
    this.loadGroupes(this.searchGroupeTerm, this.groupePage);
  }
  openGroupeDropdown() {
    this.groupeDropdownOpen = true;
    if (this.groupesSharedCollection.length === 0) {
      this.loadGroupes();
    }
  }

  onGroupeSearchChange(term: string) {
    this.groupePage = 0;
    this.groupesSharedCollection = [];
    this.groupeHasMore = true;
    this.loadGroupes(term);
  }

  onGroupeScroll(event: Event) {
    const el = event.target as HTMLElement;
    if (el.scrollTop + el.clientHeight >= el.scrollHeight - 20 && this.groupeHasMore && !this.isGroupeLoading) {
      this.groupePage++;
      this.loadGroupes(this.searchGroupeTerm, this.groupePage);
    }
  }
  protected subscribeToSaveResponse(result: Observable<HttpResponse<ISendSms>>): void {
    console.log('result2', result);
    result.pipe(finalize(() => this.onSaveFinalize())).subscribe({
      next: (result: any) => this.onSaveSuccess(result),
      error: (error: any) => this.onSaveError(error),
    });
  }

  protected onSaveSuccess(result: any): void {
    console.log('result', result);
    this.router.navigate(['/send-sms', result.body.id, 'view']);
    //this.previousState();
  }

  protected onSaveError(error: any): void {
    // Api for inheritance.
    console.log('error', error);
    this.messageError = error.error.message + error.error.detail;
  }

  protected onSaveFinalize(): void {
    this.isSaving = false;
  }

  protected updateForm(sendSms: ISendSms): void {
    this.sendSms = sendSms;
    this.sendSmsFormService.resetForm(this.editForm, sendSms);
    if (sendSms.template_id) {
      this.templateService.find(sendSms.template_id).subscribe(template => {
        if (template.body) {
          this.editForm.patchValue({
            sender: template.body.expediteur,
          });
        }
      });
    }
    this.extendedUsersSharedCollection = this.extendedUserService.addExtendedUserToCollectionIfMissing<IExtendedUser>(
      this.extendedUsersSharedCollection,
      sendSms.user,
    );
    this.contactsSharedCollection = this.contactService.addContactToCollectionIfMissing<IContact>(
      this.contactsSharedCollection,
      sendSms.destinateur,
    );
    this.groupesSharedCollection = this.groupeService.addGroupeToCollectionIfMissing<IGroupe>(
      this.groupesSharedCollection,
      sendSms.destinataires,
    );
    this.referentielsSharedCollection = this.referentielService.addReferentielToCollectionIfMissing<IReferentiel>(
      this.referentielsSharedCollection,
      sendSms.statut,
    );
  }

  protected loadRelationshipsOptions(): void {
    this.extendedUserService
      .query()
      .pipe(map((res: HttpResponse<IExtendedUser[]>) => res.body ?? []))
      .pipe(
        map((extendedUsers: IExtendedUser[]) =>
          this.extendedUserService.addExtendedUserToCollectionIfMissing<IExtendedUser>(extendedUsers, this.sendSms?.user),
        ),
      )
      .subscribe((extendedUsers: IExtendedUser[]) => (this.extendedUsersSharedCollection = extendedUsers));

    this.loadContacts();
    this.loadGroupes();
    this.referentielService
      .query()
      .pipe(map((res: HttpResponse<IReferentiel[]>) => res.body ?? []))
      .pipe(
        map((referentiels: IReferentiel[]) =>
          this.referentielService.addReferentielToCollectionIfMissing<IReferentiel>(referentiels, this.sendSms?.statut),
        ),
      )
      .subscribe((referentiels: IReferentiel[]) => (this.referentielsSharedCollection = referentiels));
  }

  adjustHeight(event: Event): void {
    const target = event.target as HTMLTextAreaElement;
    target.style.height = 'auto';
    target.style.height = `${target.scrollHeight}px`;
  }

  get message(): string {
    return this.editForm.get('msgdata')?.value || '';
  }

  get messageCount(): number {
    return Math.ceil(this.remainingCharacters / this.maxCharactersPerMessage) || 1;
  }
}
