import { Component, inject, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ContactService } from '../service/contact.service';
import { FormsModule } from '@angular/forms';
import { NgClass, NgForOf, NgIf, DatePipe } from '@angular/common';
import { ToastComponent } from '../../toast/toast.component';
import { IContact, ImportHistory, Page } from '../contact.model';
import { AccountService } from '../../../core/auth/account.service';

@Component({
  selector: 'jhi-import-detail',
  templateUrl: './import-detail.component.html',
  standalone: true,
  imports: [FormsModule, NgClass, NgForOf, NgIf, DatePipe, ToastComponent],
})
export class ImportDetailComponent implements OnInit {
  importHistory: ImportHistory | null = null;
  contacts: IContact[] = [];
  isLoading = false;
  currentPage = 0;
  pageSize = 10;
  totalElements = 0;
  loadingSpinner = false;
  totalPages = 0;
  bulkId: string | null = null;
  public router = inject(Router);
  @ViewChild('toast', { static: true }) toast!: ToastComponent;
  constructor(
    private contactService: ContactService,
    private accountService: AccountService,
    private route: ActivatedRoute,
  ) {}

  ngOnInit(): void {
    this.bulkId = this.route.snapshot.paramMap.get('bulkId');

    this.accountService.identity(true).subscribe();
    if (this.bulkId) {
      this.loadImportDetails(this.bulkId);
      this.loadContacts(this.bulkId);
    }
  }

  loadImportDetails(bulkId: string): void {
    this.isLoading = true;
    this.contactService.getImportHistoryByBulkId(bulkId).subscribe({
      next: (importHistory: ImportHistory) => {
        this.importHistory = importHistory;
        this.isLoading = false;
      },
      error: (err: any) => {
        this.isLoading = false;
        console.error('Error loading import details:', err);
        // Assuming ToastComponent is available
        this.showToast("Erreur lors de la récupération des détails de l'import.", 'error');
      },
    });
  }

  loadContacts(bulkId: string, page: number = this.currentPage, size: number = this.pageSize): void {
    this.isLoading = true;
    this.contactService.getContactsByBulkId(bulkId, page, size).subscribe({
      next: (response: Page<IContact>) => {
        this.contacts = response.content || [];

        this.totalElements = response.totalElements || 0;
        this.totalPages = response.totalPages || 0;
        this.currentPage = response.number || 0;
        this.isLoading = false;
      },
      error: (err: any) => {
        this.isLoading = false;
        console.error('Error loading contacts:', err);
        this.showToast('Erreur lors de la récupération des contacts.', 'error');
      },
    });
  }
  view(contact: IContact) {
    this.router.navigate(['/contact', contact.id, 'view']);
  }
  changePage(page: number): void {
    if (page >= 0 && page < this.totalPages && this.bulkId) {
      this.currentPage = page;
      this.loadContacts(this.bulkId);
    }
  }

  exportContacts(): void {
    this.loadingSpinner = true;
    if (!this.bulkId) {
      this.showToast('Aucun import sélectionné.', 'error');
      return;
    }
    this.contactService.exportContactsByBulkId(this.bulkId).subscribe({
      next: (blob: Blob) => {
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.setAttribute('href', url);
        link.setAttribute('download', `contacts_${this.bulkId}.csv`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
        this.loadingSpinner = false;
        this.showToast('Contacts exportés avec succès.', 'success');
      },
      error: (err: any) => {
        this.loadingSpinner = false;
        console.error('Error exporting contacts:', err);
        this.showToast("Erreur lors de l'exportation des contacts.", 'error');
      },
    });
  }

  showToast(message: string, type: 'success' | 'error'): void {
    // Assuming ToastComponent has a showToast method
    const toast = (this as any).toast as ToastComponent;
    if (toast) {
      toast.showToast(message, type);
    }
  }
}
