import { Component, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { interval, Subscription } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { ContactService } from '../service/contact.service';
import { ImportHistory, Page, ProgressStatus } from '../contact.model';
import { DuplicateContactsResponse } from '../list/contact.component';
import { ToastComponent } from '../../toast/toast.component';
import { FormsModule } from '@angular/forms';
import { DatePipe, NgClass, NgForOf, NgIf } from '@angular/common';

@Component({
  selector: 'jhi-import-result',
  templateUrl: './import-result.component.html',
  standalone: true,
  imports: [ToastComponent, FormsModule, NgIf, NgClass, DatePipe, NgForOf],
})
export class ImportResultComponent implements OnInit, OnDestroy {
  progressStatus: { [bulkId: string]: ProgressStatus } = {};
  progressSubscriptions: { [bulkId: string]: Subscription } = {};
  importHistory: ImportHistory[] = [];

  isLoading = false;
  progressId = '';
  currentPage = 0;
  pageSize = 10;
  totalElements = 0;
  totalPages = 0;
  searchQuery = '';
  @ViewChild('toast', { static: true }) toast!: ToastComponent;
  constructor(private contactService: ContactService) {}

  ngOnInit(): void {
    this.loadImportHistory();
  }

  goToDetail(bulkId: string): void {
    const token = sessionStorage.getItem('jhi-authenticationToken');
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

  loadImportHistory(page: number = this.currentPage, size: number = this.pageSize, search: string = this.searchQuery): void {
    this.isLoading = true;
    this.contactService.getImportHistory(page, size, search).subscribe({
      next: (response: Page<ImportHistory>) => {
        console.log('response', response);
        this.importHistory = response.content;
        this.totalElements = response.totalElements;
        this.totalPages = response.totalPages;
        this.currentPage = response.number;
        this.isLoading = false;
        // Démarrer le polling pour les imports en cours
        this.importHistory.forEach(importItem => {
          if (importItem.status === 'PENDING') {
            this.startProgressPolling(importItem.bulkId);
          }
        });
      },
      error: (err: any) => {
        this.isLoading = false;
        this.toast.showToast("Erreur lors de la récupération de l'historique.", 'error');
      },
    });
  }

  onSearchChange(search: string): void {
    this.searchQuery = search;
    this.currentPage = 0; // Réinitialiser à la première page
    this.loadImportHistory();
  }

  changePage(page: number): void {
    if (page >= 0 && page < this.totalPages) {
      this.currentPage = page;
      this.loadImportHistory();
    }
  }

  startProgressPolling(bulkId: string): void {
    if (!bulkId || this.progressSubscriptions[bulkId]) return;
    this.progressSubscriptions[bulkId] = interval(1000)
      .pipe(switchMap(() => this.contactService.getProgress(bulkId)))
      .subscribe({
        next: (status: ProgressStatus) => {
          this.progressStatus[bulkId] = status;
          if (status.completed) {
            this.stopProgressPolling(bulkId);
            this.toast.showToast('Insertion terminée.', 'success');
            this.loadImportHistory();
          }
        },
        error: (err: any) => {
          this.stopProgressPolling(bulkId);
          this.toast.showToast('Erreur lors de la récupération de la progression.', 'error');
        },
      });
  }

  stopProgressPolling(bulkId: string): void {
    if (this.progressSubscriptions[bulkId]) {
      this.progressSubscriptions[bulkId].unsubscribe();
      delete this.progressSubscriptions[bulkId];
    }
  }

  formatTime(seconds: number): string {
    if (seconds <= 0) return '0s';
    const minutes = Math.floor(seconds / 60);
    const remainingSeconds = Math.round(seconds % 60);
    return minutes > 0 ? `${minutes}m ${remainingSeconds}s` : `${remainingSeconds}s`;
  }

  load(): void {
    // Logique pour recharger les données si nécessaire (par exemple, liste des contacts)
  }

  ngOnDestroy(): void {
    Object.keys(this.progressSubscriptions).forEach(bulkId => {
      this.stopProgressPolling(bulkId);
    });
  }
}
