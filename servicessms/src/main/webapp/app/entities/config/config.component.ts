// meta-config.component.ts
import { Component, computed, inject, OnInit, ViewChild } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ToastrService } from 'ngx-toastr';
import { ConfigService, PartnerConfigurationDTO } from './config.service';
import { DecimalPipe, NgClass, NgForOf, NgIf, NgSwitch, NgSwitchCase, PercentPipe } from '@angular/common';
import { ToastComponent } from '../toast/toast.component';
import { AccountService } from '../../core/auth/account.service';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  selector: 'app-config',
  templateUrl: './config.component.html',
  standalone: true,
  imports: [NgClass, ReactiveFormsModule, NgIf, FormsModule, NgForOf, NgSwitch, NgSwitchCase, PercentPipe, DecimalPipe, ToastComponent],
  styleUrls: ['./config.component.scss'],
})
export class ConfigComponent implements OnInit {
  // Configuration principale
  configForm!: FormGroup;
  webhookCopied = false;
  testError: string | null = null;
  testLoading = false;
  testSuccess: boolean | null = null;
  verified = false;
  persistenceForm!: FormGroup;
  result?: PartnerConfigurationDTO;
  isAdmin = computed(() => this.accountService.hasAnyAuthority('ROLE_ADMIN'));
  private accountService = inject(AccountService);
  private router = inject(Router);
  // États UI
  loading = false;
  isConfigured = false;
  showAdminOptions = false;
  partnerForm!: FormGroup;
  @ViewChild('toast', { static: true }) toast!: ToastComponent;
  constructor(
    private fb: FormBuilder,
    private configService: ConfigService,
  ) {}

  ngOnInit(): void {
    this.initForms();
    this.loadConfiguration();
    // this.loadConfig();
  }
  goToConfigAdmin() {
    this.router.navigate(['config-admin']);
  }
  togglePanel(): void {
    this.showAdminOptions = !this.showAdminOptions;
  }

  private initForms(): void {
    // Configuration principale
    this.configForm = this.fb.group({
      businessId: ['', Validators.required],
      accessToken: ['', Validators.required],
      phoneNumberId: ['', Validators.required],
      appId: ['', Validators.required],
    });
  }

  saveConfig(): void {
    if (this.configForm.invalid) {
      this.markFormTouched();
      return;
    }
    this.loading = true;
    const cfg: PartnerConfigurationDTO = this.configForm.value;
    this.configService.saveMetaConfig(cfg).subscribe({
      next: dto => {
        this.loading = false;
        this.isConfigured = true;
        this.toast.showToast('Configuration sauvegardée ✅', 'success');
      },
      error: () => {
        this.loading = false;
        this.toast.showToast('Erreur de sauvegarde ❌', 'error');
      },
    });
  }

  private markFormTouched(): void {
    Object.values(this.configForm.controls).forEach(c => c.markAsTouched());
  }

  onFieldChange(field: string): void {
    this.isConfigured = false;
    this.testSuccess = null;
    this.verified = false;
  }

  testConfig(): void {
    if (this.configForm.invalid) {
      this.markFormTouched();
      return;
    }
    this.testLoading = true;
    this.testError = null;

    const cfg: PartnerConfigurationDTO = this.configForm.value;
    this.configService.testMetaConfig(cfg).subscribe({
      next: () => {
        this.testLoading = false;
        this.testSuccess = true;
      },
      error: (err: HttpErrorResponse) => {
        this.testLoading = false;
        this.testSuccess = false;
        // on affiche le 'detail' renvoyé par le back
        this.testError = err.error?.detail || 'Test échoué';
      },
    });
  }

  get webhookUrl(): string {
    return `${window.location.origin}/api/webhook`;
  }
  copyWebhook(): void {
    const text = this.webhookUrl;

    if (navigator.clipboard?.writeText) {
      // Cas moderne (HTTPS)
      navigator.clipboard.writeText(text).then(
        () => this.onCopySuccess(),
        () => this.onCopyError(),
      );
    } else {
      // Fallback HTTP / anciens navigateurs
      this.fallbackCopy(text);
    }
  }

  private onCopySuccess() {
    this.webhookCopied = true;
    this.toast.showToast('Webhook copié 🔗', 'success');
    setTimeout(() => (this.webhookCopied = false), 3000);
  }

  private onCopyError() {
    this.toast.showToast('Échec de la copie', 'error');
  }

  /**
   * Copie en mode “legacy” pour HTTP ou non-support Clipboard API
   */
  private fallbackCopy(text: string) {
    const textarea = document.createElement('textarea');
    textarea.value = text;
    // On veut que l’utilisateur ne le voie pas
    textarea.style.position = 'fixed';
    textarea.style.left = '-9999px';
    document.body.appendChild(textarea);

    textarea.focus();
    textarea.select();

    try {
      const successful = document.execCommand('copy');
      if (successful) {
        this.onCopySuccess();
      } else {
        this.onCopyError();
      }
    } catch {
      this.onCopyError();
    }

    document.body.removeChild(textarea);
  }

  private loadConfiguration(): void {
    this.configService.getMetaConfig().subscribe({
      next: dto => {
        console.log('dto', dto);
        if (dto == null) {
          this.initForms();
        } else {
          this.configForm.patchValue(dto);
          if (dto.verified) {
            this.verified = true;
          }
          this.isConfigured = true;
        }
      },
      error: () => {
        // pas de config existante → on reste sur formulaire vide
      },
    });
  }
}
