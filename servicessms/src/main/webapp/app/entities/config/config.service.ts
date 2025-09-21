// config.service.ts
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, throwError } from 'rxjs';
import { catchError, tap } from 'rxjs/operators';
import { Config } from '@fortawesome/fontawesome-svg-core';
export interface PartnerConfigurationDTO {
  id: number;
  userLogin: string;
  accessToken: string;
  businessId: string;
  phoneNumberId: string;
  appId: string;
  verified: boolean;
}
@Injectable({
  providedIn: 'root',
})
export class ConfigService {
  private apiUrl = '/api/configuration';

  constructor(private http: HttpClient) {}

  /** Récupère la config du user courant */
  getMetaConfig(): Observable<PartnerConfigurationDTO> {
    return this.http.get<PartnerConfigurationDTO>(`${this.apiUrl}/partner`);
  }

  createForPartner(userLogin: string, accessToken: string): Observable<PartnerConfigurationDTO> {
    return this.http.post<PartnerConfigurationDTO>(`${this.apiUrl}/partner`, { userLogin, accessToken });
  }
  saveMetaConfig(config: PartnerConfigurationDTO): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/partner`, config);
  }

  /** Teste la configuration auprès de Meta */
  testMetaConfig(config: PartnerConfigurationDTO): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/partner/test`, config);
  }
}
