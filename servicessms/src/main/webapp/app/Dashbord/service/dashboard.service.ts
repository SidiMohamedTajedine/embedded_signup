import { inject, Injectable } from '@angular/core';
import { ApplicationConfigService } from 'app/core/config/application-config.service';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DailyStats, StatsResponseDTO } from '../dashboard.model';

@Injectable({
  providedIn: 'root',
})
export class DashboardService {
  constructor() {}

  protected http = inject(HttpClient);
  protected applicationConfigService = inject(ApplicationConfigService);
  protected baseUrl = this.applicationConfigService.getEndpointFor('api/send-sms');

  getDeliveryStatusStats(): Observable<{ [key: string]: number }> {
    return this.http.get<{ [key: string]: number }>(`${this.baseUrl}/delivery-status`);
  }

  getIsSentStatistics(): Observable<Record<string, number>> {
    return this.http.get<Record<string, number>>(`${this.baseUrl}/is-sent-statistics`);
  }

  getStatsLast7Days(): Observable<DailyStats[]> {
    return this.http.get<DailyStats[]>(`${this.baseUrl}/stats-last-7-days`);
  }

  getStatsByDateRange(startDate?: string, endDate?: string): Observable<StatsResponseDTO> {
    let params = new HttpParams();

    if (startDate) {
      params = params.set('startDate', startDate);
    }
    if (endDate) {
      params = params.set('endDate', endDate);
    }

    return this.http.get<StatsResponseDTO>(`${this.baseUrl}/stats-by-range`, { params });
  }
}
