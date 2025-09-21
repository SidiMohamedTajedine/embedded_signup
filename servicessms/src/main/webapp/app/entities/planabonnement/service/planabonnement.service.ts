import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';

import { isPresent } from 'app/core/util/operators';
import { ApplicationConfigService } from 'app/core/config/application-config.service';
import { createRequestOption } from 'app/core/request/request-util';
import { IPlanabonnement, NewPlanabonnement } from '../planabonnement.model';

export type PartialUpdatePlanabonnement = Partial<IPlanabonnement> & Pick<IPlanabonnement, 'id'>;

export type EntityResponseType = HttpResponse<IPlanabonnement>;
export type EntityArrayResponseType = HttpResponse<IPlanabonnement[]>;

@Injectable({ providedIn: 'root' })
export class PlanabonnementService {
  protected http = inject(HttpClient);
  protected applicationConfigService = inject(ApplicationConfigService);

  protected resourceUrl = this.applicationConfigService.getEndpointFor('api/planabonnements');

  create(planabonnement: NewPlanabonnement): Observable<EntityResponseType> {
    return this.http.post<IPlanabonnement>(this.resourceUrl, planabonnement, { observe: 'response' });
  }

  update(planabonnement: IPlanabonnement): Observable<EntityResponseType> {
    return this.http.put<IPlanabonnement>(`${this.resourceUrl}/${this.getPlanabonnementIdentifier(planabonnement)}`, planabonnement, {
      observe: 'response',
    });
  }

  partialUpdate(planabonnement: PartialUpdatePlanabonnement): Observable<EntityResponseType> {
    return this.http.patch<IPlanabonnement>(`${this.resourceUrl}/${this.getPlanabonnementIdentifier(planabonnement)}`, planabonnement, {
      observe: 'response',
    });
  }

  find(id: number): Observable<EntityResponseType> {
    return this.http.get<IPlanabonnement>(`${this.resourceUrl}/${id}`, { observe: 'response' });
  }

  query(req?: any): Observable<EntityArrayResponseType> {
    const options = createRequestOption(req);
    return this.http.get<IPlanabonnement[]>(this.resourceUrl, { params: options, observe: 'response' });
  }

  delete(id: number): Observable<HttpResponse<{}>> {
    return this.http.delete(`${this.resourceUrl}/${id}`, { observe: 'response' });
  }

  getPlanabonnementIdentifier(planabonnement: Pick<IPlanabonnement, 'id'>): number {
    return planabonnement.id;
  }

  comparePlanabonnement(o1: Pick<IPlanabonnement, 'id'> | null, o2: Pick<IPlanabonnement, 'id'> | null): boolean {
    return o1 && o2 ? this.getPlanabonnementIdentifier(o1) === this.getPlanabonnementIdentifier(o2) : o1 === o2;
  }

  addPlanabonnementToCollectionIfMissing<Type extends Pick<IPlanabonnement, 'id'>>(
    planabonnementCollection: Type[],
    ...planabonnementsToCheck: (Type | null | undefined)[]
  ): Type[] {
    const planabonnements: Type[] = planabonnementsToCheck.filter(isPresent);
    if (planabonnements.length > 0) {
      const planabonnementCollectionIdentifiers = planabonnementCollection.map(planabonnementItem =>
        this.getPlanabonnementIdentifier(planabonnementItem),
      );
      const planabonnementsToAdd = planabonnements.filter(planabonnementItem => {
        const planabonnementIdentifier = this.getPlanabonnementIdentifier(planabonnementItem);
        if (planabonnementCollectionIdentifiers.includes(planabonnementIdentifier)) {
          return false;
        }
        planabonnementCollectionIdentifiers.push(planabonnementIdentifier);
        return true;
      });
      return [...planabonnementsToAdd, ...planabonnementCollection];
    }
    return planabonnementCollection;
  }
}
