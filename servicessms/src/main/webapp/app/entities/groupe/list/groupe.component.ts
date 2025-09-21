import { Component, NgZone, inject, OnInit, computed } from '@angular/core';
import { HttpHeaders } from '@angular/common/http';
import { ActivatedRoute, Data, ParamMap, Router, RouterModule } from '@angular/router';
import { combineLatest, filter, Observable, Subscription, tap } from 'rxjs';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { FormsModule } from '@angular/forms';

import SharedModule from 'app/shared/shared.module';
import { sortStateSignal, SortDirective, SortByDirective, type SortState, SortService } from 'app/shared/sort';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { ItemCountComponent } from 'app/shared/pagination';

import { ITEMS_PER_PAGE, PAGE_HEADER, TOTAL_COUNT_RESPONSE_HEADER } from 'app/config/pagination.constants';
import { SORT, ITEM_DELETED_EVENT, DEFAULT_SORT_DATA } from 'app/config/navigation.constants';
import { IGroupe } from '../groupe.model';
import { EntityArrayResponseType, GroupeService } from '../service/groupe.service';
import { GroupeDeleteDialogComponent } from '../delete/groupe-delete-dialog.component';
import { IContact } from '../../contact/contact.model';
import { AccountService } from '../../../core/auth/account.service';

@Component({
  standalone: true,
  selector: 'jhi-groupe',
  templateUrl: './groupe.component.html',
  imports: [
    RouterModule,
    FormsModule,
    SharedModule,
    SortDirective,
    SortByDirective,
    DurationPipe,
    FormatMediumDatetimePipe,
    FormatMediumDatePipe,
    ItemCountComponent,
  ],
})
export class GroupeComponent implements OnInit {
  subscription: Subscription | null = null;
  groupes?: IGroupe[];
  isLoading = false;
  contacts: IContact[] = [];
  sortState = sortStateSignal({});
  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  itemsPerPage = ITEMS_PER_PAGE;
  totalItems = 0;
  page = 1;
  totalPages: number = 1;

  errorMessage: string | null = null;
  successMessage: string | null = null;

  // Terme de recherche utilisé pour filtrer les groupes
  searchTerm: string = '';
  private accountService = inject(AccountService);
  public router = inject(Router);
  protected groupeService = inject(GroupeService);
  protected activatedRoute = inject(ActivatedRoute);
  protected sortService = inject(SortService);
  protected modalService = inject(NgbModal);
  protected ngZone = inject(NgZone);

  trackId = (_index: number, item: IGroupe): number => this.groupeService.getGroupeIdentifier(item);

  ngOnInit(): void {
    this.subscription = combineLatest([this.activatedRoute.queryParamMap, this.activatedRoute.data])
      .pipe(
        tap(([params, data]) => this.fillComponentAttributeFromRoute(params, data)),
        tap(() => this.load()),
      )
      .subscribe();
  }

  delete(groupe: IGroupe): void {
    const modalRef = this.modalService.open(GroupeDeleteDialogComponent, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.groupe = groupe;
    modalRef.closed
      .pipe(
        filter(reason => reason === ITEM_DELETED_EVENT),
        tap(() => this.load()),
      )
      .subscribe();
  }

  view(groupe: IGroupe): void {
    // Logique pour afficher le détail d'un groupe (à compléter)
    this.router.navigate(['/groupe', groupe.id, 'view']);
  }

  edit(groupe: IGroupe): void {
    // Logique pour éditer un groupe (à compléter)
    this.router.navigate(['/groupe', groupe.id, 'edit']);
  }

  load(): void {
    this.queryBackend().subscribe({
      next: (res: EntityArrayResponseType) => {
        this.onResponseSuccess(res);
      },
      error: err => {
        this.isLoading = false;
        this.errorMessage = 'Erreur lors du chargement des données.';
        console.error(err);
      },
    });
  }

  // Déclenché lors de la modification de la valeur du champ de recherche
  onSearch(): void {
    this.page = 1; // réinitialiser la page lors d'une nouvelle recherche
    this.load();
  }

  navigateToWithComponentValues(event: SortState): void {
    this.handleNavigation(this.page, event);
  }

  navigateToPage(page: number): void {
    this.handleNavigation(page, this.sortState());
  }

  protected fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    const page = params.get(PAGE_HEADER);
    this.page = +(page ?? 1);
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data[DEFAULT_SORT_DATA]));
  }

  protected onResponseSuccess(response: EntityArrayResponseType): void {
    this.fillComponentAttributesFromResponseHeader(response.headers);
    const dataFromBody = this.fillComponentAttributesFromResponseBody(response.body);
    this.groupes = dataFromBody;
    // Calculer le nombre total de pages
    this.totalPages = Math.ceil(this.totalItems / this.itemsPerPage);
  }

  protected fillComponentAttributesFromResponseBody(data: IGroupe[] | null): IGroupe[] {
    return data ?? [];
  }

  protected fillComponentAttributesFromResponseHeader(headers: HttpHeaders): void {
    this.totalItems = Number(headers.get(TOTAL_COUNT_RESPONSE_HEADER));
  }

  protected queryBackend(): Observable<EntityArrayResponseType> {
    this.isLoading = true;
    const queryObject: any = {
      page: this.page - 1,
      size: this.itemsPerPage,
      sort: this.sortService.buildSortParam(this.sortState()),
      search: this.searchTerm, // Ajout du paramètre de recherche
    };
    return this.groupeService.query(queryObject).pipe(tap(() => (this.isLoading = false)));
  }

  protected handleNavigation(page: number, sortState: SortState): void {
    const queryParamsObj = {
      page,
      size: this.itemsPerPage,
      sort: this.sortService.buildSortParam(sortState),
      search: this.searchTerm,
    };

    this.ngZone.run(() => {
      this.router.navigate(['./'], {
        relativeTo: this.activatedRoute,
        queryParams: queryParamsObj,
      });
    });
  }

  loadContacts(groupeId: number): void {
    this.groupeService.getContactHistory(groupeId).subscribe({
      next: rest => {
        this.contacts = rest.body ?? [];
        console.log('Contacts récupérés:', this.contacts);
      },
      error: error => {
        console.error('Erreur lors du chargement des contacts', error);
      },
    });
  }

  onPageChange(event: any): void {
    this.page = event.first / event.rows + 1; // Exemple pour une pagination 0-indexée
    this.itemsPerPage = event.rows;
    this.load();
  }
}
