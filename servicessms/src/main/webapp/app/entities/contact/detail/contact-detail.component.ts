import { Component, inject, input, OnInit } from '@angular/core';
import { RouterModule } from '@angular/router';

import SharedModule from 'app/shared/shared.module';
import { DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe } from 'app/shared/date';
import { IContact } from '../contact.model';
import { IGroupe } from '../../groupe/groupe.model';
import { GroupeService } from '../../groupe/service/groupe.service';
import { HttpResponse, HttpParams } from '@angular/common/http';
import { ContactService } from '../service/contact.service';
import { ContactDeleteDialogComponent } from '../delete/contact-delete-dialog.component';
import { filter, tap } from 'rxjs';
import { ITEM_DELETED_EVENT } from '../../../config/navigation.constants';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { ToastComponent } from '../../toast/toast.component';
import { AccountService } from '../../../core/auth/account.service';

@Component({
  standalone: true,
  selector: 'jhi-contact-detail',
  templateUrl: './contact-detail.component.html',
  imports: [SharedModule, RouterModule, DurationPipe, FormatMediumDatetimePipe, FormatMediumDatePipe, ToastComponent],
})
export class ContactDetailComponent implements OnInit {
  // Utilisation de Angular Signals pour l'entrée de contact
  contact = input<IContact | null>(null);
  groupes?: IGroupe[];
  customFields: Record<string, string> = {};
  protected contactService = inject(ContactService);
  // Propriétés pour la pagination et la recherche des groupes
  groupPage: number = 1;
  groupPageSize: number = 5;
  totalGroupItems: number = 0;
  totalGroupPages: number = 1;
  searchGroup: string = '';
  protected modalService = inject(NgbModal);
  contactCustomFieldsValues: Record<string, string> = {};
  error = false;
  message = '';
  constructor(
    protected groupeService: GroupeService,
    private accountService: AccountService,
  ) {}

  ngOnInit(): void {
    //this.loadCustomFields();
    this.accountService.identity(true).subscribe();
    const currentContact = this.contact();
    if (currentContact && currentContact.id) {
      this.loadContactGroups();

      if (currentContact.customFields) {
        try {
          this.contactCustomFieldsValues = JSON.parse(currentContact.customFields);
        } catch (e) {
          this.error = true;
          this.message = 'Erreur lors du parsing des customFields du contact';
          console.error('Erreur lors du parsing des customFields du contact', e);
        }
      }
    } else {
      this.error = true;
      this.message = 'Erreur lors de récupération du contact';
    }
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
  load() {
    console.log('');
  }
  // Méthode qui charge les groupes du contact en passant les paramètres de pagination et de recherche
  loadContactGroups(): void {
    const currentContact = this.contact();
    if (!currentContact || !currentContact.id) {
      return;
    }
    const paramsObj = {
      page: (this.groupPage - 1).toString(), // en supposant que le backend attend une pagination 0-indexée
      size: this.groupPageSize.toString(),
      search: this.searchGroup,
    };
    const params = new HttpParams({ fromObject: paramsObj });
    console.log('currentContact.id', currentContact.id);
    this.groupeService.findGroupsByContactId(currentContact.id, params).subscribe({
      next: (res: HttpResponse<IGroupe[]>) => {
        console.log('res', res);
        this.groupes = res.body ?? [];
        // On récupère le nombre total d’éléments depuis l'en-tête (ex. 'X-Total-Count')
        const totalItems = res.headers.get('X-Total-Count');
        this.totalGroupItems = totalItems ? +totalItems : 0;
        this.totalGroupPages = Math.ceil(this.totalGroupItems / this.groupPageSize);
      },
      error: err => {
        this.error = true;
        this.message = 'rreur lors de la récupération des groupes';
        console.error('Erreur lors de la récupération des groupes', err);
      },
    });
  }

  // Méthode déclenchée lors de la modification du terme de recherche
  onGroupSearch(): void {
    this.groupPage = 1; // réinitialiser la page lorsque la recherche change
    this.loadContactGroups();
  }

  // Méthode pour changer la page de la liste des groupes
  changeGroupPage(page: number): void {
    if (page < 1 || page > this.totalGroupPages) {
      return;
    }
    this.groupPage = page;
    this.loadContactGroups();
  }

  previousState(): void {
    window.history.back();
  }
}
