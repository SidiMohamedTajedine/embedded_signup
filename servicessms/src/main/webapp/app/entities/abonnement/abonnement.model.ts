import { IApplication } from 'app/entities/application/application.model';
import { IExtendedUser } from 'app/entities/extended-user/extended-user.model';
import { IPlanabonnement } from 'app/entities/planabonnement/planabonnement.model';

export interface IAbonnement {
  id: number;
  aboStatut?: string | null;
  aboCompteur?: number | null;
  application?: IApplication | null;
  aboUser?: IExtendedUser | null;
  aboPlan?: IPlanabonnement | null;
  smsPrice?: number | null;
  whatsappPrice?: number | null;
}

export type NewAbonnement = Omit<IAbonnement, 'id'> & { id: null };
