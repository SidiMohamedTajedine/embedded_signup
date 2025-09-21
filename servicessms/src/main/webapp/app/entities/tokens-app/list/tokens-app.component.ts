import { Component, NgZone, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Data, ParamMap, Router, RouterModule } from '@angular/router';
import { combineLatest, filter, Observable, Subscription, tap } from 'rxjs';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';

import SharedModule from 'app/shared/shared.module';
import { sortStateSignal, SortDirective, SortByDirective, type SortState, SortService } from 'app/shared/sort';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { FormsModule } from '@angular/forms';
import { SORT, ITEM_DELETED_EVENT, DEFAULT_SORT_DATA } from 'app/config/navigation.constants';
import { ITokensApp } from '../tokens-app.model';
import { EntityArrayResponseType, TokensAppService } from '../service/tokens-app.service';
import { TokensAppDeleteDialogComponent } from '../delete/tokens-app-delete-dialog.component';
import { ITEMS_PER_PAGE } from '../../../config/pagination.constants';
import { IContact } from '../../contact/contact.model';

@Component({
  standalone: true,
  selector: 'jhi-tokens-app',
  templateUrl: './tokens-app.component.html',
  imports: [
    RouterModule,
    FormsModule,
    SharedModule,
    SortDirective,
    SortByDirective,
    DurationPipe,
    FormatMediumDatetimePipe,
    FormatMediumDatePipe,
  ],
})
export class TokensAppComponent implements OnInit {
  subscription: Subscription | null = null;
  tokensApps?: ITokensApp[];
  isLoading = false;
  isDisbabled: boolean = true; // Par défaut, le token est masqué
  itemsPerPage = ITEMS_PER_PAGE;
  totalItems = 0;
  page = 1;
  first = 0;
  rows = 10;
  sortState = sortStateSignal({});

  public router = inject(Router);
  protected tokensAppService = inject(TokensAppService);
  protected activatedRoute = inject(ActivatedRoute);
  protected sortService = inject(SortService);
  protected modalService = inject(NgbModal);
  protected ngZone = inject(NgZone);

  trackId = (_index: number, item: ITokensApp): number => this.tokensAppService.getTokensAppIdentifier(item);

  ngOnInit(): void {
    this.subscription = combineLatest([this.activatedRoute.queryParamMap, this.activatedRoute.data])
      .pipe(
        tap(([params, data]) => this.fillComponentAttributeFromRoute(params, data)),
        tap(() => {
          if (!this.tokensApps || this.tokensApps.length === 0) {
            this.load();
          }
        }),
      )
      .subscribe();
  }

  delete(tokensApp: ITokensApp): void {
    const modalRef = this.modalService.open(TokensAppDeleteDialogComponent, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.tokensApp = tokensApp;
    // unsubscribe not needed because closed completes on modal close
    modalRef.closed
      .pipe(
        filter(reason => reason === ITEM_DELETED_EVENT),
        tap(() => this.load()),
      )
      .subscribe();
  }

  load(): void {
    this.queryBackend().subscribe({
      next: (res: EntityArrayResponseType) => {
        this.onResponseSuccess(res);
      },
    });
  }
  view(contact: IContact) {}
  edit(contact: IContact) {}

  navigateToWithComponentValues(event: SortState): void {
    this.handleNavigation(this.page, event);
  }

  protected fillComponentAttributeFromRoute(params: ParamMap, data: Data): void {
    this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data[DEFAULT_SORT_DATA]));
  }

  protected onResponseSuccess(response: EntityArrayResponseType): void {
    const dataFromBody = this.fillComponentAttributesFromResponseBody(response.body);
    this.tokensApps = this.refineData(dataFromBody);
  }

  protected refineData(data: ITokensApp[]): ITokensApp[] {
    const { predicate, order } = this.sortState();
    return predicate && order ? data.sort(this.sortService.startSort({ predicate, order })) : data;
  }

  protected fillComponentAttributesFromResponseBody(data: ITokensApp[] | null): ITokensApp[] {
    return data ?? [];
  }

  protected queryBackend(): Observable<EntityArrayResponseType> {
    this.isLoading = true;
    const queryObject: any = {
      sort: this.sortService.buildSortParam(this.sortState()),
    };
    return this.tokensAppService.query(queryObject).pipe(tap(() => (this.isLoading = false)));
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

  showPopup(app: any) {
    let inputValue: any;
    if (this.isDisbabled) {
      this.isDisbabled = false;
      console.log('ici', this.isDisbabled);
      const selBox = document.createElement('textarea');
      selBox.style.position = 'fixed';
      selBox.style.left = '0';
      selBox.style.top = '0';
      selBox.style.opacity = '0';
      selBox.value = app.tokensApp.token;
      document.body.appendChild(selBox);
      selBox.focus();
      selBox.select();
      document.execCommand('copy');
      document.body.removeChild(selBox);
    } else {
      this.isDisbabled = true;
    }
  }

  generateToken(tokensApp: ITokensApp) {
    this.tokensAppService.generateToken(tokensApp.id).subscribe({
      next: (res: any) => {
        alert('The token has been generated successfully');
      },
      error: (res: any): void => {
        console.log(res);
      },
    });
  }
  navigateToPage(page: number): void {
    this.handleNavigation(page, this.sortState());
  }
}
