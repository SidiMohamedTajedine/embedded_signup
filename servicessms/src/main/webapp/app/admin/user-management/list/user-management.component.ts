import { Component, inject, OnInit, signal, WritableSignal } from '@angular/core';
import { RouterModule, ActivatedRoute, Router } from '@angular/router';
import { HttpResponse, HttpHeaders, HttpClient } from '@angular/common/http';
import { combineLatest } from 'rxjs';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { FormsModule } from '@angular/forms';
import SharedModule from 'app/shared/shared.module';
import { SortDirective, SortByDirective, sortStateSignal, SortService, SortState } from 'app/shared/sort';
import { ITEMS_PER_PAGE } from 'app/config/pagination.constants';
import { SORT } from 'app/config/navigation.constants';
import { ItemCountComponent } from 'app/shared/pagination';
import { AccountService } from 'app/core/auth/account.service';
import { UserManagementService } from '../service/user-management.service';
import { User } from '../user-management.model';
import UserManagementDeleteDialogComponent from '../delete/user-management-delete-dialog.component';

@Component({
  standalone: true,
  selector: 'jhi-user-mgmt',
  templateUrl: './user-management.component.html',
  imports: [
    RouterModule,
    FormsModule,
    SharedModule,
    UserManagementDeleteDialogComponent,
    SortDirective,
    SortByDirective,
    ItemCountComponent,
  ],
})
export default class UserManagementComponent implements OnInit {
  // searchTerm: string = '';
  // users = signal<User[] | null>(null);
  users: WritableSignal<User[]> = signal([]);

  usersList: User[] = [];
  //constructor(private http: HttpClient) {}
  //searchUsers() {
  // this.http.get<User[]>(`/api/users?lastName=${this.searchTerm}`).subscribe(data => {
  //  this.users.set(data);  // Assignez les données correctement
  //});
  // }
  // getUsers(): User[] {
  // return this.users() || [];  // Accédez à la valeur du signal
  //}

  currentAccount = inject(AccountService).trackCurrentAccount();

  isLoading = signal(false);
  totalItems = signal(0);
  itemsPerPage = ITEMS_PER_PAGE;
  page!: number;
  sortState = sortStateSignal({});

  private userService = inject(UserManagementService);
  private activatedRoute = inject(ActivatedRoute);
  private router = inject(Router);
  private sortService = inject(SortService);
  private modalService = inject(NgbModal);

  ngOnInit(): void {
    this.handleNavigation();
  }

  setActive(user: User, isActivated: boolean): void {
    this.userService.update({ ...user, activated: isActivated }).subscribe(() => this.loadAll());
  }

  trackIdentity(_index: number, item: User): number {
    return item.id!;
  }
  navigateToPage(page: number): void {
    if (page >= 1 && page <= Math.ceil(this.totalItems() / this.itemsPerPage)) {
      this.page = page;
      this.transition();
    }
  }

  deleteUser(user: User): void {
    const modalRef = this.modalService.open(UserManagementDeleteDialogComponent, { size: 'lg', backdrop: 'static' });
    modalRef.componentInstance.user = user;
    // unsubscribe not needed because closed completes on modal close
    modalRef.closed.subscribe(reason => {
      if (reason === 'deleted') {
        this.loadAll();
      }
    });
  }

  loadAll(): void {
    this.isLoading.set(true);
    this.userService
      .query({
        page: this.page - 1,
        size: this.itemsPerPage,
        sort: this.sortService.buildSortParam(this.sortState(), 'id'),
      })
      .subscribe({
        next: (res: HttpResponse<User[]>) => {
          this.isLoading.set(false);
          this.onSuccess(res.body, res.headers);
        },
        error: () => this.isLoading.set(false),
      });
  }

  transition(sortState?: SortState): void {
    this.router.navigate(['./'], {
      relativeTo: this.activatedRoute.parent,
      queryParams: {
        page: this.page,
        sort: this.sortService.buildSortParam(sortState ?? this.sortState()),
      },
    });
  }

  private handleNavigation(): void {
    combineLatest([this.activatedRoute.data, this.activatedRoute.queryParamMap]).subscribe(([data, params]) => {
      const page = params.get('page');
      this.page = +(page ?? 1);
      this.sortState.set(this.sortService.parseSortParam(params.get(SORT) ?? data['defaultSort']));
      this.loadAll();
    });
  }

  private onSuccess(users: User[] | null, headers: HttpHeaders): void {
    this.totalItems.set(Number(headers.get('X-Total-Count')));
    this.users.set(users ?? []);
  }

  onPageChange(event: any): void {
    this.page = event.first / event.rows + 1; // PrimeNG paginates with 0-based index
    this.itemsPerPage = event.rows;
  }

  protected readonly Math = Math;
}
