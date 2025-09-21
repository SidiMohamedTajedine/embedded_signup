import { Component, computed, inject, input, OnDestroy, OnInit, signal, ViewChild, WritableSignal } from '@angular/core';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';

import SharedModule from 'app/shared/shared.module';
import { DurationPipe, FormatMediumDatePipe, FormatMediumDatetimePipe } from 'app/shared/date';
import { BulkProgress, ISendSms, MessageType, PageSms, Sms } from '../send-sms.model';
import { EntityResponseType, SendSmsResponse, SendSmsService } from '../service/send-sms.service';
import { ToastModule } from 'primeng/toast';
import { MessageService } from 'primeng/api';
import { Ripple } from 'primeng/ripple';
import { ToastComponent } from '../../toast/toast.component';
import { HttpParams } from '@angular/common/http';
import { interval, Subscription, switchMap, takeWhile } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { TemplateRendererComponent } from '../../template/detailMessage/template-renderer.component';

@Component({
  standalone: true,
  selector: 'jhi-send-sms-detail',
  templateUrl: './send-sms-detail.component.html',
  imports: [
    SharedModule,
    Ripple,
    RouterModule,
    ToastModule,
    DurationPipe,
    FormatMediumDatetimePipe,
    FormatMediumDatePipe,
    ToastComponent,
    TemplateRendererComponent,
  ],
  providers: [MessageService], // ✅ Ajout du service PrimeNG
})
export class SendSmsDetailComponent implements OnDestroy, OnInit {
  sendSmsInput!: ISendSms;
  loading = false;
  isTestMode: boolean = false;
  bulkId = '';
  isLoading = false;
  messageError = '';
  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  progress = 0;
  totalRecipients = 0;
  insertionProgress = 0;
  isWhatsapp = false;
  sendProgress = 0;
  inprocess = true;
  private isPolling = false;
  etaInsert = 0;
  etaSend = 0;
  ratePerSecond = 0;
  totalSms = 0;
  elapsedSeconds = 0;
  pollingSubscription!: Subscription;
  private hasCompleted = false;
  smsList: Sms[] = [];
  isLoadingSms = false;
  insertionComplete = false;
  private pollingSub?: Subscription;
  pageSize = 10;
  currentPage = 0;
  // recherche
  searchTerm = '';
  totalPages = 0;
  id!: number; // Variable pour stocker l'ID
  @ViewChild('toast', { static: true }) toast!: ToastComponent;

  private accountService = inject(AccountService);
  constructor(
    private route: ActivatedRoute, // Pour récupérer l'ID depuis l'URL
    private sendSmsService: SendSmsService,
    private router: Router,
    private messageService: MessageService,
    // Injecter le service pour l'envoi vers le backend
  ) {
    this.route.paramMap.subscribe(params => {
      this.id = Number(params.get('id')); // Convertir en nombre
    });
  }
  ngOnInit(): void {
    // Appel de ta fonction avec l'id
    if (this.id) {
      this.loading = true;
      this.loadSendSms();
    }
  }
  parseReactionCounters(rc?: string): { [key: string]: number } {
    try {
      return rc ? JSON.parse(rc) : {};
    } catch {
      return {};
    }
  }
  sortByValueDesc = (a: any, b: any) => b.value - a.value;
  totalVotes(): number {
    const rc = this.sendSmsInput.reactionCounters;
    try {
      const obj = rc ? JSON.parse(rc) : {};
      return Object.values(obj).reduce((acc: number, val: any) => acc + Number(val), 0);
    } catch {
      return 0;
    }
  }

  goToConversation() {
    this.router.navigate(['conversations']);
  }
  openInNewTab(entityType: 'groupe' | 'contact', entityId: number | null): void {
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
  getDeliveryLabel(): string {
    const status = this.sendSmsInput.deliveryStatus?.toLowerCase();
    switch (status) {
      case 'read':
        return 'Lu';
      case 'delivered':
        return 'Distribué';
      case 'sent':
        return 'Envoyé';
      case 'pending':
        return 'En attente';
      case 'failed':
        return 'Échec';
      default:
        return 'Inconnu';
    }
  }

  loadSmsPage(): void {
    const id = this.sendSmsInput.id;
    if (!id) return;

    this.isLoadingSms = true;
    this.sendSmsService.getSmsByBulkId(id, this.currentPage, this.pageSize, this.searchTerm).subscribe({
      next: (page: PageSms) => {
        console.log('page', page);
        this.smsList = page.content;
        this.totalPages = page.totalPages;
        this.isLoadingSms = false;
      },
      error: (error: any) => {
        this.isLoadingSms = false;
        console.error('Erreur lors du chargement des SMS', error);
      },
    });
  }

  loadSendSms(): void {
    const id = this.id;
    if (id == null) {
      console.warn('Aucun ID de sendSms défini, impossible de charger.');
      return;
    }

    this.sendSmsService.getSendSmsById(id).subscribe({
      next: (smsData: ISendSms) => {
        this.loading = false;

        console.log('sms', smsData);
        this.inprocess = smsData.inprocess ?? false;
        this.sendSmsInput = smsData;
        if (this.sendSmsInput.type == MessageType.WHATSAPP) {
          this.isWhatsapp = true;
        }
        this.bulkId = this.sendSmsInput.bulkId ?? ''; // Utiliser une chaîne vide comme valeur par défaut si bulkId est null ou undefined
        if (this.sendSmsInput.isbulk) {
          if (this.sendSmsInput.inprocess && !this.hasCompleted) {
            this.startProgressPolling(this.bulkId);
          }
        }
        this.loadSmsPage();
      },
      error: (error: any) => {
        this.loading = false;
        this.messageError = 'Erreur lors du chargement du SMS' + error.error.message + error.error.detail;
        console.error('Erreur lors du chargement du SMS', error);
      },
    });
  }
  onSearchTermChange(term: string): void {
    this.searchTerm = term;
    this.currentPage = 0;
    this.loadSmsPage();
  }

  changePage(page: number): void {
    if (page >= 0 && page < this.totalPages) {
      this.currentPage = page;
      this.loadSmsPage();
    }
  }

  viewSms(sms: Sms): void {
    this.router.navigate(['send-sms/sms', sms.id]);
  }
  previousState(): void {
    window.history.back();
  }
  onRefresh() {
    this.loadSendSms();
    this.loadSmsPage();
  }
  sendSmsToBackend(id: number): void {
    this.loading = true;
    let params = new HttpParams();
    if (this.isTestMode) {
      params = params.set('test', 'true');
    }
    this.sendSmsService.sendSmsM(id, { params }).subscribe({
      next: (res: SendSmsResponse) => {
        console.log('res', res);
        this.loading = false;
        if (res.templateExiste) {
          this.bulkId = res.bulkId;
          this.totalRecipients = res.totalRecipients;
          this.onRefresh();
          if (this.sendSmsInput.isbulk) {
            if (this.bulkId) {
              this.startProgressPolling(this.bulkId);
            } else {
              this.toast.showToast('Impossible de récupérer le bulkId.', 'error');
            }
          } else {
            if (res.iSent) {
              this.sendSmsInput.isSent = true;
              this.toast.showToast('Message envoyé avec succès.', 'success');
            } else {
              this.sendSmsInput.isSent = false;
              this.toast.showToast('Échec du lancement de l’envoi.', 'error');
            }
          }
        } else {
          this.toast.showToast('Template non approuvé.', 'warn');
        }
      },
      error: (error: any) => {
        this.loading = false;
        console.error('error', error);
        this.messageError = error.error.message + error.error.detail;
        this.toast.showToast('Échec du lancement de l’envoi.', 'error');
      },
    });
  }
  get pendingInsertion(): number {
    // nombre de SMS restants à insérer dans la BDD
    return this.totalRecipients - this.ratePerSecond * this.etaInsert;
  }

  // et de même pour pendingSend s’il vous faut :
  get pendingSend(): number {
    return (this.insertionProgress / 100) * this.totalRecipients * (1 - this.sendProgress / 100);
  }
  private startProgressPolling(bulkId: string): void {
    this.isLoading = true;
    this.hasCompleted = false;
    this.isPolling = true;

    this.pollingSub = interval(300)
      .pipe(
        takeWhile(() => this.isPolling), // ✅ stop stream cleanly
        switchMap(() => this.sendSmsService.getBulkProgress(bulkId, this.id ?? 0)),
      )
      .subscribe({
        next: (p: BulkProgress) => {
          this.totalRecipients = p.totalRecipients;
          this.ratePerSecond = p.ratePerSecond;
          this.elapsedSeconds = p.elapsedSeconds;
          this.insertionComplete = p.insertionComplete;

          if (!p.insertionComplete) {
            this.insertionProgress = p.insertionProgress;
            this.etaInsert = p.remainingInsertSeconds;
            this.sendProgress = 0;
            this.etaSend = 0;
          } else {
            this.insertionProgress = 100;
            this.sendProgress = p.sendProgress;
            this.etaSend = p.remainingSendSeconds;
          }

          if (!this.hasCompleted && (p.inserted >= p.totalRecipients || !this.inprocess)) {
            this.hasCompleted = true;
            this.stopPolling();
            this.loadSendSms();
            this.toast.showToast('Traitement terminé.', 'success');
          }
        },
        error: () => {
          this.stopPolling();
          this.toast.showToast('Erreur lors du suivi de progression.', 'error');
        },
      });
  }

  private stopPolling(): void {
    this.isLoading = false;
    this.isPolling = false; // ✅ force the observable to stop
    this.pollingSub?.unsubscribe();
    this.pollingSub = undefined;
  }

  ngOnDestroy(): void {
    this.stopPolling();
  }
  // showTestNotification() {
  //   this.messageService.add({ severity: 'success', summary: 'Test', detail: 'Notification Test', life: 3000 });
  // }
  protected readonly Math = Math;
  protected readonly Object = Object;
}
