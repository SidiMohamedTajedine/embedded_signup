// src/app/components/sms-detail/sms-template-renderer.component.ts
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { SendSmsService } from '../service/send-sms.service';
import { MessageType, Sms } from '../send-sms.model';
import { DatePipe, NgClass, NgIf } from '@angular/common';
import { TemplateRendererComponent } from '../../template/detailMessage/template-renderer.component';

@Component({
  selector: 'app-sms-detail',
  templateUrl: './sms_detail.component.html',
  standalone: true,
  imports: [DatePipe, NgClass, NgIf, TemplateRendererComponent],
})
export class SmsDetailComponent implements OnInit {
  sms?: Sms;
  loading = false;
  error = '';
  isSms = true;
  constructor(
    private route: ActivatedRoute,
    private service: SendSmsService,
  ) {}

  ngOnInit(): void {
    const smsId = Number(this.route.snapshot.paramMap.get('smsId'));
    if (smsId) {
      this.fetchSms(smsId);
    }
  }

  private fetchSms(id: number): void {
    this.loading = true;
    this.service.getSmsById(id).subscribe({
      next: sms => {
        this.sms = sms;
        console.log('sms', sms);
        if (this.sms.type == MessageType.WHATSAPP) {
          this.isSms = false;
        }
        this.loading = false;
      },
      error: () => {
        this.error = 'Impossible de charger le détail du SMS.';
        this.loading = false;
      },
    });
  }

  goBack(): void {
    window.history.back();
  }

  protected readonly Math = Math;
}
