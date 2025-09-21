import { IService } from 'app/entities/service/service.model';
import { IReferentiel } from 'app/entities/referentiel/referentiel.model';

export interface IPlanabonnement {
  id: number;
  abpPrix?: number | null;
  abpNbrAcces?: number | null;
  abpSevice?: IService | null;
  abptype?: IReferentiel | null;
}

export type NewPlanabonnement = Omit<IPlanabonnement, 'id'> & { id: null };
