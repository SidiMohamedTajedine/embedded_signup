import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpResponse, HttpParams } from '@angular/common/http';
import { map, Observable } from 'rxjs';

import dayjs from 'dayjs/esm';

import { isPresent } from 'app/core/util/operators';
import { ApplicationConfigService } from 'app/core/config/application-config.service';
import { createRequestOption } from 'app/core/request/request-util';
import { BulkProgress, ISendSms, NewSendSms, PageSms, Sms } from '../send-sms.model';

export type PartialUpdateSendSms = Partial<ISendSms> & Pick<ISendSms, 'id'>;

type RestOf<T extends ISendSms | NewSendSms> = Omit<T, 'sendateEnvoi'> & {
  sendateEnvoi?: string | null;
};
export interface SendSmsResponse {
  bulkId: string;
  totalRecipients: number;
  templateExiste: boolean;
  iSent: boolean;
}
export type RestSendSms = RestOf<ISendSms>;

export type NewRestSendSms = RestOf<NewSendSms>;

export type PartialUpdateRestSendSms = RestOf<PartialUpdateSendSms>;

export type EntityResponseType = HttpResponse<ISendSms>;
export type EntityArrayResponseType = HttpResponse<ISendSms[]>;

@Injectable({ providedIn: 'root' })
export class SendSmsService {
  protected http = inject(HttpClient);
  protected applicationConfigService = inject(ApplicationConfigService);

  protected resourceUrl = this.applicationConfigService.getEndpointFor('api/send-sms');

  create(sendSms: NewSendSms): Observable<EntityResponseType> {
    const copy = this.convertDateFromClient(sendSms);
    return this.http
      .post<RestSendSms>(this.resourceUrl, copy, { observe: 'response' })
      .pipe(map(res => this.convertResponseFromServer(res)));
  }

  update(sendSms: ISendSms): Observable<EntityResponseType> {
    const copy = this.convertDateFromClient(sendSms);
    return this.http
      .put<RestSendSms>(`${this.resourceUrl}/${this.getSendSmsIdentifier(sendSms)}`, sendSms, { observe: 'response' })
      .pipe(map(res => this.convertResponseFromServer(res)));
  }

  partialUpdate(sendSms: PartialUpdateSendSms): Observable<EntityResponseType> {
    const copy = this.convertDateFromClient(sendSms);
    return this.http
      .patch<RestSendSms>(`${this.resourceUrl}/${this.getSendSmsIdentifier(sendSms)}`, copy, { observe: 'response' })
      .pipe(map(res => this.convertResponseFromServer(res)));
  }

  find(id: number): Observable<EntityResponseType> {
    return this.http
      .get<RestSendSms>(`${this.resourceUrl}/${id}`, { observe: 'response' })
      .pipe(map(res => this.convertResponseFromServer(res)));
  }
  getSendSmsById(id: number): Observable<ISendSms> {
    return this.http.get<ISendSms>(`${this.resourceUrl}/ById/${id}`);
  }
  query(req?: any): Observable<EntityArrayResponseType> {
    const options = createRequestOption(req);
    return this.http
      .get<RestSendSms[]>(this.resourceUrl, { params: options, observe: 'response' })
      .pipe(map(res => this.convertResponseArrayFromServer(res)));
  }

  delete(id: number): Observable<HttpResponse<{}>> {
    return this.http.delete(`${this.resourceUrl}/${id}`, { observe: 'response' });
  }

  getSendSmsIdentifier(sendSms: Pick<ISendSms, 'id'>): number {
    return sendSms.id;
  }

  compareSendSms(o1: Pick<ISendSms, 'id'> | null, o2: Pick<ISendSms, 'id'> | null): boolean {
    return o1 && o2 ? this.getSendSmsIdentifier(o1) === this.getSendSmsIdentifier(o2) : o1 === o2;
  }

  addSendSmsToCollectionIfMissing<Type extends Pick<ISendSms, 'id'>>(
    sendSmsCollection: Type[],
    ...sendSmsToCheck: (Type | null | undefined)[]
  ): Type[] {
    const sendSms: Type[] = sendSmsToCheck.filter(isPresent);
    if (sendSms.length > 0) {
      const sendSmsCollectionIdentifiers = sendSmsCollection.map(sendSmsItem => this.getSendSmsIdentifier(sendSmsItem));
      const sendSmsToAdd = sendSms.filter(sendSmsItem => {
        const sendSmsIdentifier = this.getSendSmsIdentifier(sendSmsItem);
        if (sendSmsCollectionIdentifiers.includes(sendSmsIdentifier)) {
          return false;
        }
        sendSmsCollectionIdentifiers.push(sendSmsIdentifier);
        return true;
      });
      return [...sendSmsToAdd, ...sendSmsCollection];
    }
    return sendSmsCollection;
  }

  protected convertDateFromClient<T extends ISendSms | NewSendSms | PartialUpdateSendSms>(sendSms: T): RestOf<T> {
    return {
      ...sendSms,
      sendateEnvoi: sendSms.sendateEnvoi?.toJSON() ?? null,
    };
  }

  protected convertDateFromServer(restSendSms: RestSendSms): ISendSms {
    return {
      ...restSendSms,
      sendateEnvoi: restSendSms.sendateEnvoi ? dayjs(restSendSms.sendateEnvoi) : undefined,
    };
  }

  protected convertResponseFromServer(res: HttpResponse<RestSendSms>): HttpResponse<ISendSms> {
    return res.clone({
      body: res.body ? this.convertDateFromServer(res.body) : null,
    });
  }

  protected convertResponseArrayFromServer(res: HttpResponse<RestSendSms[]>): HttpResponse<ISendSms[]> {
    return res.clone({
      body: res.body ? res.body.map(item => this.convertDateFromServer(item)) : null,
    });
  }

  sendSmsM(id: number, options?: { params: HttpParams }): Observable<SendSmsResponse> {
    // On s’assure que responseType est JSON (par défaut)
    return this.http.post<SendSmsResponse>(`${this.resourceUrl}/send/${id}`, {}, options);
  }
  getBulkTest(bulkId: string, smsId?: number): Observable<BulkProgress> {
    let params = new HttpParams();

    if (smsId != null) {
      params = params.set('sendSmsId', smsId.toString());
    }

    if (bulkId) {
      params = params.set('bulkId', bulkId);
    }

    return this.http.get<BulkProgress>(`${this.resourceUrl}/sms/progress/test`, { params });
  }

  getBulkProgress(bulkId: string, smsId?: number): Observable<BulkProgress> {
    let params = new HttpParams();

    if (smsId != null) {
      params = params.set('sendSmsId', smsId.toString());
    }

    if (bulkId) {
      params = params.set('bulkId', bulkId);
    }

    return this.http.get<BulkProgress>(`${this.resourceUrl}/sms/progress`, { params });
  }

  getSmsStats(periode: string): Observable<number> {
    // Créer les paramètres de la requête
    let params = new HttpParams().set('periode', periode);

    // Envoyer la requête GET avec les paramètres

    console.log('params');
    return this.http.get<number>(`${this.resourceUrl}/sms/stats/${periode}`);
  }
  getSmsByBulkId(bulkId: number, page: number = 0, size: number = 10, search?: string): Observable<PageSms> {
    let params = new HttpParams().set('page', page.toString()).set('size', size.toString());
    if (search?.trim()) {
      params = params.set('search', search.trim());
    }
    return this.http.get<PageSms>(`${this.resourceUrl}/sms/by-bulk/${bulkId}`, { params });
  }
  getSmsById(smsId: number): Observable<Sms> {
    return this.http.get<Sms>(`${this.resourceUrl}/sms/${smsId}`);
  }
  getTotalSendMSCount(): Observable<number> {
    return this.http.get<number>(`${this.resourceUrl}/count`);
  }
}
