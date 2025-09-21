import { Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { DataService } from './data.service';
import { FormsModule } from '@angular/forms';
import { NgClass, NgIf } from '@angular/common';
import { AccountService } from '../../core/auth/account.service';

@Component({
  selector: 'app-admin-data-delete',
  templateUrl: './admin-data-delete.component.html',
  standalone: true,
  imports: [FormsModule, NgIf, NgClass],
})
export class AdminDataDeleteComponent {
  codeSecret = '';
  accessGranted = false;
  private accountService = inject(AccountService);
  readonly correctSecretCode = 'Richatt2025!';
  sendSmsId: number | null = null;
  isLoading = false;
  message: string = '';
  success: boolean = true;

  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  constructor(
    private dataService: DataService,
    private router: Router,
  ) {}

  verifySecretCode() {
    if (this.codeSecret === this.correctSecretCode) {
      this.accessGranted = true;
    } else {
      alert('Code secret incorrect.');
    }
  }

  deleteAllContacts() {
    if (confirm('Es-tu sûr de vouloir supprimer TOUS les contacts ?')) {
      this.dataService.deleteAllContacts().subscribe(() => {
        alert('Tous les contacts ont été supprimés.');
      });
    }
  }
  deleteAllTempales() {
    if (confirm('Es-tu sûr de vouloir supprimer TOUS les templates ?')) {
      this.dataService.deleteAllTemplates().subscribe(() => {
        alert('Tous les templaets ont été supprimés.');
      });
    }
  }
  deleteAllSms() {
    if (confirm('Es-tu sûr de vouloir supprimer TOUS les SMS ?')) {
      this.dataService.deleteAllSms().subscribe(() => {
        alert('Tous les SMS ont été supprimés.');
      });
    }
  }
  syncDeliveryStatus(): void {
    if (!this.sendSmsId) {
      this.showMessage('Veuillez entrer un ID.', false);
      return;
    }
    this.isLoading = true;
    this.dataService.syncDeliveryStatus(this.sendSmsId).subscribe({
      next: () => this.showMessage('Synchronisation DeliveryStatus réussie.', true),
      error: () => this.showMessage('Erreur lors de la synchronisation.', false),
    });
  }

  updateSendSmsStatus(): void {
    if (!this.sendSmsId) {
      this.showMessage('Veuillez entrer un ID.', false);
      return;
    }
    this.isLoading = true;
    this.dataService.updateSendSmsStatus(this.sendSmsId).subscribe({
      next: () => this.showMessage('Mise à jour des totaux réussie.', true),
      error: () => this.showMessage('Erreur lors de la mise à jour.', false),
    });
  }

  confirmAndDeleteSendSms(): void {
    if (!this.sendSmsId) {
      this.showMessage('Veuillez entrer un ID.', false);
      return;
    }
    if (!confirm(`Voulez-vous vraiment supprimer send_sms ID=${this.sendSmsId} ?`)) return;

    this.isLoading = true;
    this.dataService.deleteSendSms(this.sendSmsId).subscribe({
      next: () => this.showMessage('SendSms supprimé avec succès.', true),
      error: () => this.showMessage('Erreur lors de la suppression.', false),
    });
  }

  private showMessage(msg: string, success: boolean) {
    this.message = msg;
    this.success = success;
    this.isLoading = false;
    setTimeout(() => (this.message = ''), 4000);
  }
}
