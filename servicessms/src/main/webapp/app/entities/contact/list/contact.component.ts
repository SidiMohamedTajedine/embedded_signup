import { Component, NgZone, inject, OnInit, computed, ViewChild, ElementRef, HostListener } from '@angular/core';
import { HttpHeaders, HttpParams } from '@angular/common/http';
import { ActivatedRoute, Data, ParamMap, Router, RouterModule } from '@angular/router';
import { combineLatest, filter, interval, Observable, Subscription, switchMap, takeWhile, tap } from 'rxjs';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';

import SharedModule from 'app/shared/shared.module';
import { sortStateSignal, SortDirective, SortByDirective, type SortState, SortService } from 'app/shared/sort';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { ItemCountComponent } from 'app/shared/pagination';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ITEMS_PER_PAGE, PAGE_HEADER, TOTAL_COUNT_RESPONSE_HEADER } from 'app/config/pagination.constants';
import { SORT, ITEM_DELETED_EVENT, DEFAULT_SORT_DATA } from 'app/config/navigation.constants';
import { DataUtils } from 'app/core/util/data-util.service';
import { CustomFieldPayload, IContact, ProgressStatus } from '../contact.model';

import { FileUploadModule } from 'primeng/fileupload';
import { EntityArrayResponseType, ContactService } from '../service/contact.service';
import { ContactDeleteDialogComponent } from '../delete/contact-delete-dialog.component';
import { FileextraitService } from 'app/entities/fileextrait/service/fileextrait.service';
import { ConfirmationService, MessageService } from 'primeng/api';
import { PaginatorModule } from 'primeng/paginator';
import { AccountService } from '../../../core/auth/account.service';
import { GroupeService } from '../../groupe/service/groupe.service';
import { IGroupe } from '../../groupe/groupe.model';
import { ToastComponent } from '../../toast/toast.component';
// @ts-ignore
import { ImportResultComponent } from '../import-result/import-result.component';

interface PageEvent {
  first: number;
  rows: number;
  page: number;
  pageCount: number;
}

export interface DuplicateContactsResponse {
  uniqueContacts: any[];
  duplicateContacts: any[];
  errorContacts: any[];
  totalFileLines: number;
  totalInserted: number;
  totalDuplicates: number;
  totalErrors: number;
  errorFileLocation?: string;
  duplicateFileLocation?: string;
  progressId?: string;
}
interface CustomField {
  label: string;
  maxLength: number;
}
@Component({
  standalone: true,
  selector: 'jhi-contact',
  templateUrl: './contact.component.html',
  styleUrls: ['./contact.component.scss'],
  imports: [
    PaginatorModule,
    RouterModule,
    FormsModule,
    SharedModule,
    SortDirective,
    SortByDirective,
    DurationPipe,
    FormatMediumDatetimePipe,
    FormatMediumDatePipe,
    ItemCountComponent,
    FileUploadModule,
    ToastComponent,
    ImportResultComponent,
    ReactiveFormsModule,
  ],
  providers: [ConfirmationService, MessageService],
})
export class ContactComponent implements OnInit {
  subscription: Subscription | null = null;
  contacts?: IContact[] = [];
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    const clickedInsideDropdown = this.dropdownContainer?.nativeElement.contains(target);
    const clickedInsideInput = this.searchInput?.nativeElement.contains(target);

    if (this.dropdownOpen && !clickedInsideDropdown && !clickedInsideInput) {
      this.dropdownOpen = false;
    }
  }
  isImport = false;
  isLoadingCustomFields = false;
  @ViewChild('searchInput') searchInput!: ElementRef;
  @ViewChild('dropdownContainer') dropdownContainer!: ElementRef;
  validContacts: IContact[] = [];
  dublantContacts: IContact[] = [];
  isLoading = false;
  selectedGroupId: number | null = null;
  selectedTab: string = 'contacts';
  groups: IGroupe[] = [];
  myfiles: any = [];
  uploadedFiles: any[] = [];
  sortState = sortStateSignal({});
  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  groupService = inject(GroupeService);
  cleanedContacts: IContact[] = [];
  duplicateContacts: IContact[] = [];
  error: IContact[] = [];
  itemsPerPage = 10;
  totalItems = 0;
  page = 1;
  first = 0;
  rows = 10;
  currentPage: number = 1;
  progressId: string | null = null;
  progressSubscription: Subscription | null = null;
  progressStatus: ProgressStatus | null = null;
  pageSize: number = 10;
  totalCount: number = 0;
  fieldForm!: FormGroup;
  isSubmitting = false;
  submitError = '';
  formError = '';
  hasMore: boolean = false;
  customFields: Record<string, CustomField> = {};
  newCustomField: string = '';
  searchTerm2: string = '';
  showFileUpload: boolean = false;
  dropdownOpen: boolean = false;
  totalPages = 0; // sera mis à jour après réception de la réponse
  searchTerm: string = '';
  loadingMore: boolean = false;
  itemsPerPageOptions: number[] = [10, 20, 25, 30, 50];
  importResult: DuplicateContactsResponse | null = null;
  public router = inject(Router);
  protected fileextraitService = inject(FileextraitService);
  protected contactService = inject(ContactService);
  private accountService = inject(AccountService);
  protected activatedRoute = inject(ActivatedRoute);
  protected sortService = inject(SortService);
  protected dataUtils = inject(DataUtils);
  protected modalService = inject(NgbModal);
  protected ngZone = inject(NgZone);
  @ViewChild('toast', { static: true }) toast!: ToastComponent;
  trackId = (_index: number, item: IContact): number => this.contactService.getContactIdentifier(item);
  constructor(private fb: FormBuilder) {}
  ngOnInit(): void {
    this.loadValidContacts();
    this.loadParamImput();
    this.loadCustomFields();
    this.loadGroups();
    console.log('isAdmin', this.isAdmin());
    this.loadDublantContacts();
    this.subscription = combineLatest([this.activatedRoute.queryParamMap, this.activatedRoute.data])
      .pipe(
        tap(([params, data]) => this.fillComponentAttributeFromRoute(params, data)),
        tap(() => this.load()),
      )
      .subscribe();
  }
  loadParamImput() {
    this.activatedRoute.queryParamMap.subscribe(params => {
      this.isImport = params.get('isImport') === 'true';

      if (this.isImport) {
        this.showFileUpload = true;
      }
    });
  }
  byteSize(base64String: string): string {
    return this.dataUtils.byteSize(base64String);
  }

  openFile(base64String: string, contentType: string | null | undefined): void {
    return this.dataUtils.openFile(base64String, contentType);
  }
  openDropdown(): void {
    this.dropdownOpen = true;
  }

  delete(contact: IContact): void {
    const modalRef = this.modalService.open(ContactDeleteDialogComponent, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.contact = contact;
    modalRef.closed
      .pipe(
        filter(reason => reason === ITEM_DELETED_EVENT),
        tap(() => this.load()),
      )
      .subscribe();
  }

  view(contact: IContact) {
    this.router.navigate(['/contact', contact.id, 'view']);
  }
  edit(contact: IContact) {
    this.router.navigate(['/contact', contact.id, 'edit']);
  }

  load(): void {
    this.queryBackend().subscribe({
      next: (res: EntityArrayResponseType) => this.onResponseSuccess(res),
    });
  }
  loadMore(): void {
    if (!this.hasMore) return;
    this.loadingMore = true;
    this.currentPage++;
    const params: HttpParams = new HttpParams()
      .set('page', (this.currentPage - 1).toString())
      .set('size', this.pageSize.toString())
      .set('search', this.searchTerm2);
    this.groupService.query(params).subscribe(
      (response: any) => {
        this.groups = [...this.groups, ...(response.body || [])];
        const totalItems = +response.headers.get('X-Total-Count')! || 0;
        this.hasMore = this.groups.length < totalItems;
        this.loadingMore = false;
      },
      () => {
        this.loadingMore = false;
      },
    );
  }
  formatTime(seconds: number): string {
    if (seconds <= 0) return '0s';
    const minutes = Math.floor(seconds / 60);
    const remainingSeconds = Math.round(seconds % 60);
    return minutes > 0 ? `${minutes}m ${remainingSeconds}s` : `${remainingSeconds}s`;
  }

  startProgressPolling(progressId: string): void {
    if (!progressId) return;
    this.progressSubscription = interval(1000) // Poll every 1 second
      .pipe(switchMap(() => this.contactService.getProgress(progressId)))
      .subscribe({
        next: (status: ProgressStatus) => {
          console.log('status', status);
          this.progressStatus = status;
          if (status.completed) {
            this.stopProgressPolling();
            this.load();
            this.toast.showToast('Insertion terminée.', 'success');
          }
        },
        error: (err: any) => {
          this.stopProgressPolling();
          this.toast.showToast('Erreur lors de la récupération de la progression.', 'error');
        },
      });
  }
  stopProgressPolling(): void {
    if (this.progressSubscription) {
      this.progressSubscription.unsubscribe();
      this.progressSubscription = null;
    }
  }
  selectGroup(group: IGroupe): void {
    this.selectedGroupId = group.id;
    this.dropdownOpen = false;
    // Vous pouvez aussi éventuellement mettre à jour searchTerm avec le titre sélectionné si besoin
    this.searchTerm2 = group.grotitre ?? '';
  }
  // Méthodes de pagination corrigées :
  prevPage(): void {
    if (this.page > 1) {
      this.page--;
      this.handleNavigation(this.page, this.sortState());
      this.load();
    }
  }

  nextPage(): void {
    if (this.page < this.totalPages) {
      this.page++;
      this.handleNavigation(this.page, this.sortState());
      this.load();
    }
  }

  goToPage(pageNumber: number): void {
    this.page = pageNumber;
    this.handleNavigation(this.page, this.sortState());
    this.load();
  }

  navigateToWithComponentValues(event: SortState): void {
    this.handleNavigation(this.page, event);
  }

  selectTab(tabName: string): void {
    this.selectedTab = tabName;
  }

  toggleFileUpload(): void {
    this.showFileUpload = !this.showFileUpload;
  }

  loadValidContacts(): void {
    this.contactService.getValidContacts().subscribe({
      next: contacts => {
        this.validContacts = contacts;
        console.log('Contacts validés : ', this.validContacts);
      },
      error: error => console.error('Erreur lors de la récupération des contacts validés', error),
    });
  }
  onSearch2(): void {
    this.currentPage = 1; // réinitialisation à la première page
    this.loadGroups();
  }

  changePage(page: number): void {
    if (page >= 1) {
      this.currentPage = page;
      this.loadGroups();
    }
  }

  loadDublantContacts(): void {
    this.contactService.getDoublantContacts().subscribe({
      next: contacts => {
        this.dublantContacts = contacts;
        console.log('Contacts doublons : ', this.dublantContacts);
      },
      error: error => console.error('Erreur lors de la récupération des contacts doublons', error),
    });
  }
  customFieldKeys(): string[] {
    return Object.keys(this.customFields);
  }
  loadGroups(): void {
    // Construire les paramètres pour la pagination et la recherche

    const queryObject: any = {
      page: this.page - 1,
      size: this.itemsPerPage,
      sort: this.sortService.buildSortParam(this.sortState()),
      search: this.searchTerm2, // Ajout du paramètre de recherche
    };
    this.groupService.query(queryObject).subscribe({
      next: data => {
        this.groups = data.body || [];
        const total = data.headers.get('X-Total-Count');
        this.totalCount = total ? +total : 0;
        // Vérifier s'il y a d'autres éléments à charger
        this.hasMore = this.groups.length < this.totalCount;
        console.log('Succès group service', data);
      },
      error: err => {
        console.error('Erreur groupeService', err);
      },
    });
  }

  onFileSelect(event: any): void {
    if (event.target.files && event.target.files.length > 0) {
      this.uploadedFiles = Array.from(event.target.files);
      // Réinitialiser le récapitulatif à chaque nouvelle sélection
      this.importResult = null;
    }
  }

  importContacts(insert: boolean = true): void {
    if (!this.selectedGroupId) {
      this.toast.showToast('Veuillez sélectionner un groupe.', 'error');
      return;
    }
    if (this.uploadedFiles.length === 0) {
      this.toast.showToast('Veuillez sélectionner un fichier CSV.', 'error');
      return;
    }
    const file = this.uploadedFiles[0];
    this.isLoading = true;
    this.contactService.cleanContacts(file, this.selectedGroupId, insert).subscribe({
      next: (res: DuplicateContactsResponse) => {
        this.importResult = res;
        const infoMessage =
          res.totalErrors === 0
            ? insert
              ? `${res.totalInserted} contacts valides insérés.`
              : `${res.totalInserted} contacts valides détectés.`
            : `${res.totalErrors} lignes en erreur détectées.`;
        this.toast.showToast(infoMessage, 'success');
        this.load();
        this.isLoading = false;
        if (insert && res.progressId) {
          this.progressId = res.progressId;
          if (res.totalInserted > 0) {
            this.startProgressPolling(this.progressId);
          }
        }
      },
      error: (err: any) => {
        this.toast.showToast("Erreur lors de l'importation du fichier.", 'error');
        this.isLoading = false;
      },
    });
  }

  removeFile(): void {
    this.uploadedFiles = [];
    this.importResult = null;
    this.toast.showToast('Le fichier sélectionné a été supprimé.', 'info');
  }

  goToDetail(): void {
    const token = sessionStorage.getItem('jhi-authenticationToken');
    const bulkId = this.progressId;
    if (token && bulkId) {
      const url = `/detail-import/${bulkId}`;
      const newWindow = window.open(url, '_blank');

      if (newWindow) {
        newWindow.addEventListener('load', () => {
          try {
            newWindow.sessionStorage.setItem('jhi-authenticationToken', token);
          } catch (error) {
            console.error('Impossible d’écrire dans le sessionStorage du nouvel onglet', error);
          }
        });
      } else {
        console.error('Impossible d’ouvrir le nouvel onglet');
        this.toast.showToast('Impossible d’ouvrir les détails dans un nouvel onglet.', 'error');
      }
    } else {
      console.error('Token ou bulkId manquant');
      this.toast.showToast('Erreur : informations manquantes pour ouvrir les détails.', 'error');
    }
  }

  // Méthode pour déclencher le téléchargement du fichier d'erreur/doublon
  downloadFile(fileLocation: string, type: 'error' | 'duplicate'): void {
    const downloadObs =
      type === 'error' ? this.contactService.downloadErrorFile(fileLocation) : this.contactService.downloadDuplicateFile(fileLocation);

    downloadObs.subscribe(
      (data: Blob) => {
        // Créer une URL pour le Blob
        const downloadUrl = window.URL.createObjectURL(data);
        const link = document.createElement('a');
        link.href = downloadUrl;
        // Utilisez le nom du fichier pour le téléchargement
        link.download = fileLocation;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(downloadUrl);
      },
      error => {
        console.error('Erreur lors du téléchargement du fichier:', error);
      },
    );
  }
  showModal = false;
  addField(): void {
    if (this.fieldForm.invalid) {
      this.markFormGroupTouched(this.fieldForm);
      return;
    }

    const formValue = this.fieldForm.value;
    const api = formValue.apiName.trim();
    const label = formValue.label.trim();
    const max = formValue.maxLength;

    if (this.customFields[api]) {
      this.toast.showToast('Ce champ existe déjà', 'error');
      return;
    }

    this.customFields[api] = { label, maxLength: max };
    this.fieldForm.reset({ apiName: '', label: '', maxLength: 15 });
    this.toast.showToast(`Champ "${label}" ajouté`, 'success');
  }

  removeField(key: string): void {
    if (confirm(`Êtes-vous sûr de vouloir supprimer le champ "${this.customFields[key].label}" ?`)) {
      delete this.customFields[key];
      this.toast.showToast('Champ supprimé', 'success');
    }
  }
  openModal(): void {
    this.showModal = true;
  }

  loadCustomFields(): void {
    this.initForm();
    this.isLoadingCustomFields = true;
    this.contactService.getCustomFields().subscribe({
      next: fields => {
        this.customFields = fields;
        this.isLoadingCustomFields = false;
      },
      error: err => {
        console.error('Erreur lors du chargement des custom fields', err);
        this.toast.showToast('Impossible de charger les champs personnalisés', 'error');
        this.isLoadingCustomFields = false;
      },
    });
  }
  initForm(): void {
    this.fieldForm = this.fb.group({
      apiName: ['', [Validators.required, Validators.pattern(/^[a-zA-Z][a-zA-Z0-9]*$/), Validators.maxLength(30)]],
      label: ['', [Validators.required, Validators.maxLength(50)]],
      maxLength: [15, [Validators.required, Validators.min(1), Validators.max(500)]],
    });
  }
  closeModal() {
    this.showModal = false;
    this.initForm();
  }

  countCustomFields(): number {
    return this.customFieldKeys().length;
  }
  saveCustomFields(): void {
    if (this.countCustomFields() === 0) {
      this.toast.showToast('Aucun champ à enregistrer', 'error');
      return;
    }

    this.isSubmitting = true;
    const payload: CustomFieldPayload[] = Object.entries(this.customFields).map(([apiName, { label, maxLength }]) => ({
      apiName,
      label,
      maxLength,
    }));

    this.contactService.createCustomFields(payload).subscribe({
      next: () => {
        this.toast.showToast('Champs personnalisés enregistrés avec succès', 'success');
        this.closeModal();
        this.isSubmitting = false;
      },
      error: err => {
        console.error("Erreur lors de l'enregistrement", err);
        this.toast.showToast("Échec de l'enregistrement des champs personnalisés", 'error');
        this.isSubmitting = false;
      },
    });
  }
  private markFormGroupTouched(formGroup: FormGroup): void {
    Object.values(formGroup.controls).forEach(control => {
      control.markAsTouched();
      if ((control as any).controls) {
        this.markFormGroupTouched(control as FormGroup);
      }
    });
  }

  // Form validation helpers
  hasError(controlName: string, errorName: string): boolean {
    const control = this.fieldForm.get(controlName);
    return (control?.touched && control?.hasError(errorName)) || false;
  }

  getFieldErrorMessage(fieldName: string): string {
    const control = this.fieldForm.get(fieldName);

    if (!control || !control.touched) {
      return '';
    }

    if (control.hasError('required')) {
      return 'Ce champ est obligatoire';
    }

    if (fieldName === 'apiName' && control.hasError('pattern')) {
      return 'Doit commencer par une lettre et ne contenir que des lettres et des chiffres';
    }

    if (control.hasError('min')) {
      return `Valeur minimum: ${control.errors?.['min'].min}`;
    }

    if (control.hasError('max')) {
      return `Valeur maximum: ${control.errors?.['max'].max}`;
    }

    if (control.hasError('maxLength')) {
      return `Maximum ${control.errors?.['maxLength'].requiredLength} caractères`;
    }

    return 'Valeur invalide';
  }
  protected fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    const page = params.get(PAGE_HEADER);
    this.page = +(page ?? 1);
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data[DEFAULT_SORT_DATA]));
  }

  protected onResponseSuccess(response: EntityArrayResponseType): void {
    this.fillComponentAttributesFromResponseHeader(response.headers);
    const dataFromBody = this.fillComponentAttributesFromResponseBody(response.body);

    this.contacts = dataFromBody.reverse();
  }

  protected fillComponentAttributesFromResponseBody(data: IContact[] | null): IContact[] {
    return data ?? [];
  }

  protected fillComponentAttributesFromResponseHeader(headers: HttpHeaders): void {
    this.totalItems = Number(headers.get(TOTAL_COUNT_RESPONSE_HEADER));
    this.totalPages = Math.ceil(this.totalItems / this.itemsPerPage);
  }

  protected queryBackend(): Observable<EntityArrayResponseType> {
    const { page } = this;
    this.isLoading = true;
    const pageToLoad: number = page;
    const queryObject: any = {
      page: pageToLoad - 1, // Le back-end attend une page commençant à 0
      size: this.itemsPerPage,
      sort: this.sortService.buildSortParam(this.sortState()),
    };

    if (this.searchTerm && this.searchTerm.trim().length > 0) {
      queryObject['search'] = this.searchTerm.trim();
    }

    return this.contactService.query(queryObject).pipe(tap(() => (this.isLoading = false)));
  }

  onSearch(): void {
    this.page = 1;
    this.handleNavigation(this.page, this.sortState());
    this.load();
  }

  protected handleNavigation(page: number, sortState: SortState): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage,
      sort: this.sortService.buildSortParam(sortState),
    };

    this.ngZone.run(() => {
      this.router.navigate(['./'], {
        relativeTo: this.activatedRoute,
        queryParams: queryParamsObj,
      });
    });
  }
  getDisplayedPages(): (number | string)[] {
    const totalPages = this.totalPages;
    const currentPage = this.page;
    const delta = 2;
    const range: (number | string)[] = [];
    const rangeWithDots: (number | string)[] = [];
    let l: number | undefined;

    for (let i = 1; i <= totalPages; i++) {
      if (i === 1 || i === totalPages || (i >= currentPage - delta && i <= currentPage + delta)) {
        range.push(i);
      }
    }

    for (let i of range) {
      if (l !== undefined && typeof i === 'number') {
        if (i - l === 2) {
          rangeWithDots.push(l + 1);
        } else if (i - l > 2) {
          rangeWithDots.push('...');
        }
      }
      rangeWithDots.push(i);
      if (typeof i === 'number') {
        l = i;
      }
    }

    return rangeWithDots;
  }
  isNumber(value: any): value is number {
    return typeof value === 'number';
  }
  changeItemsPerPage(): void {
    this.currentPage = 1; // remise à zéro ou réinitialisation de la pagination
    this.load();
  }

  protected readonly Math = Math;
}
