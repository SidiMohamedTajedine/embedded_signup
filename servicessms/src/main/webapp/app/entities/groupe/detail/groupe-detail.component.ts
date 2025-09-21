import { Component, input } from '@angular/core';
import { Route, Router, RouterModule } from '@angular/router';

import SharedModule from 'app/shared/shared.module';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { IGroupe } from '../groupe.model';
import { ActivatedRoute } from '@angular/router';
import { GroupeService } from '../../groupe/service/groupe.service';
import { IContact } from '../../contact/contact.model';
import { DialogModule } from 'primeng/dialog';
import { ContactService } from 'app/entities/contact/service/contact.service';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { HttpParams, HttpResponse } from '@angular/common/http';
import { AccountService } from '../../../core/auth/account.service';
@Component({
  standalone: true,
  selector: 'jhi-groupe-detail',
  templateUrl: './groupe-detail.component.html',
  imports: [
    SharedModule,
    DialogModule,
    RouterModule,
    ReactiveFormsModule,
    DropdownModule,
    FormsModule,
    InputTextModule,
    DurationPipe,
    FormatMediumDatetimePipe,
    FormatMediumDatePipe,
  ],
})
export class GroupeDetailComponent {
  groupe = input<IGroupe | null>(null);
  searchTerm: string = '';
  allContacts?: IContact[];
  filtredContacts?: IContact[];

  groupeId!: number;
  id!: number;
  contacts?: IContact[];
  showFileUpload: boolean = false; // Par défaut, le div est masqué
  showFileUpload1: boolean = false; // Par défaut, le div est masqué
  visible: boolean = false;
  visible1: boolean = false;
  contactPage: number = 1;
  contactPageSize: number = 5;
  totalContactItems: number = 0;
  totalContactPages: number = 1;
  totalItems = 0;
  // Terme de recherche pour filtrer les contacts
  searchContact: string = '';
  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private accountService: AccountService,
    private groupeService: GroupeService,
    private contactService: ContactService,
  ) {
    this.groupeId = +this.route.snapshot.paramMap.get('id')!;
    if (this.groupeId) {
      this.loadContacts(this.groupeId);
    }
  }

  previousState(): void {
    window.history.back();
  }

  ngOnInit(): void {
    this.accountService.identity(true).subscribe();
  }
  goToListContact(isImport: boolean = false) {
    this.router.navigate(['contact'], { queryParams: { isImport } });
  }

  // Chargement des contacts associés au groupe en utilisant pagination & recherche
  loadContacts(groupeId: number): void {
    const paramsObj = {
      page: (this.contactPage - 1).toString(), // Pagination 0-indexée pour le backend
      size: this.contactPageSize.toString(),
      search: this.searchContact,
    };
    const params = new HttpParams({ fromObject: paramsObj });
    this.groupeService.getContactHistory(groupeId, params).subscribe({
      next: (res: HttpResponse<IContact[]>) => {
        this.contacts = res.body ?? [];
        // Récupération du total d'éléments à partir des en-têtes HTTP (ex. 'X-Total-Count')
        const total = res.headers.get('X-Total-Count');
        this.totalItems = total !== null ? Number(total) : 0;

        this.totalContactItems = total ? +total : 0;
        this.totalContactPages = Math.ceil(this.totalContactItems / this.contactPageSize);
      },
      error: error => {
        console.error('Erreur lors du chargement des contacts', error);
      },
    });
  }

  // Méthode déclenchée lors de la saisie dans la barre de recherche
  onContactSearch(): void {
    this.contactPage = 1; // Réinitialise la page à 1 lorsque le terme change
    if (this.groupeId) {
      this.loadContacts(this.groupeId);
    }
  }

  // Méthode pour changer de page
  changeContactPage(page: number): void {
    if (page < 1 || page > this.totalContactPages) {
      return;
    }
    this.contactPage = page;
    if (this.groupeId) {
      this.loadContacts(this.groupeId);
    }
  }

  showDialog() {
    this.visible = true;
  }
}
