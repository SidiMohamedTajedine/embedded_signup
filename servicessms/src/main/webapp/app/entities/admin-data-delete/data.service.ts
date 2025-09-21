import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApplicationConfigService } from '../../core/config/application-config.service';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class DataService {
  constructor(private http: HttpClient) {}
  protected applicationConfigService = inject(ApplicationConfigService);
  protected resourceUrl = this.applicationConfigService.getEndpointFor('api/contacts');
  protected resourceUrlT = this.applicationConfigService.getEndpointFor('api/templates');
  protected resourceUrl2 = this.applicationConfigService.getEndpointFor('api/send-sms');
  protected baseUrl = this.applicationConfigService.getEndpointFor('api/whats-apps');

  deleteAllContacts() {
    return this.http.delete(`${this.resourceUrl}/delete-all`);
  }
  deleteAllTemplates() {
    return this.http.delete(`${this.resourceUrlT}/delete-all`);
  }
  deleteAllSms() {
    return this.http.delete(`${this.resourceUrl2}/delete-all`);
  }
  syncDeliveryStatus(sendSmsId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${sendSmsId}/sync-delivery-status`, {});
  }

  /**
   * Met à jour les totaux et le statut global de send_sms
   */
  updateSendSmsStatus(sendSmsId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${sendSmsId}/update-status`, {});
  }

  deleteSendSms(sendSmsId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/delete/${sendSmsId}`);
  }
}
