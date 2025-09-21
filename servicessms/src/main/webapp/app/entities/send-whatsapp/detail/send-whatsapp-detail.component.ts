import { Component, OnInit } from '@angular/core';
import { WhatsappService } from '../service/whatsapp.service';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormatMediumDatetimePipe } from 'app/shared/date';
import { ContactService } from 'app/entities/contact/service/contact.service';
import { SendSmsDetailComponent } from '../../send-sms/detail/send-sms-detail.component';

@Component({
  selector: 'jhi-send-whatsapp-detail',
  standalone: true,
  imports: [CommonModule, FormatMediumDatetimePipe, RouterModule, SendSmsDetailComponent],
  templateUrl: './send-whatsapp-detail.component.html',
  styleUrl: './send-whatsapp-detail.component.scss',
})
export class SendWhatsappDetailComponent implements OnInit {
  sendWhatsappItem: any = null;
  loading = false;
  template: any;

  constructor(
    protected activatedRoute: ActivatedRoute,
    protected whatsappService: WhatsappService,
    protected contactService: ContactService,
  ) {}

  ngOnInit(): void {
    this.loading = true;
    this.activatedRoute.params.subscribe(params => {
      const id = params['id'];
      if (id) {
        this.whatsappService.getSendWhatsappById(id).subscribe({
          next: res => {
            this.sendWhatsappItem = res;
            console.log('send', res);
            this.getSpecificTemplate(this.sendWhatsappItem.templateId);
            this.loading = false;
          },
          error: () => {
            this.loading = false;
          },
        });
      } else {
        this.loading = false;
      }
    });
  }

  sendWhatsapp(): any | null {
    return this.sendWhatsappItem;
  }
  sendWhatsapps(): void {
    if (this.sendWhatsappItem?.isSent) {
      return;
    }
    this.contactService.find(this.sendWhatsappItem.recipientContact.id).subscribe({
      next: (response: any) => {
        const contelephone = response.body.contelephone;
        const payload = {
          recipientPhoneNumber: contelephone,
          templateName: this.template.name,
          // parameters: this.template.components,
        };
        this.whatsappService.sendWhatsapp(payload).subscribe({
          next: res => {
            console.log('Message envoyé avec succès:', res);
            this.sendWhatsappItem.isSent = true; // pour désactiver le bouton si besoin
            this.whatsappService.update(this.sendWhatsappItem.id, this.sendWhatsappItem).subscribe({
              next: updateRes => {
                console.log('isSent mis à jour dans la base:', updateRes);
                this.sendWhatsappItem.isSent = true; // MAJ locale pour l'affichage
              },
              error: err => {
                console.error('Erreur lors de la mise à jour de isSent:', err);
              },
            });
          },
          error: err => {
            console.error('Erreur lors de l’envoi du message:', err);
          },
        });
      },
      error: err => {
        console.error('Erreur en récupérant le contact:', err);
      },
    });
  }

  previousState(): void {
    window.history.back();
  }

  sendWhatsappToBackend(id: number): void {
    // Exemple d'action manuelle de renvoi, à adapter
    console.log('Envoi WhatsApp avec l’ID :', id);
    // Appelle ton backend ici si tu veux relancer un envoi par exemple
  }

  getSpecificTemplate(id: number): void {
    this.whatsappService.getWhatsappTemplates(true).subscribe(res => {
      const found = res.find(t => t.id === id.toString());
      if (found) {
        this.template = found;
      }
    });
  }
}
