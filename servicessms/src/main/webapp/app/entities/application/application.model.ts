import { IApi } from 'app/entities/api/api.model';
import { IPlanabonnement } from 'app/entities/planabonnement/planabonnement.model';
import { IExtendedUser } from 'app/entities/extended-user/extended-user.model';

export interface IApplication {
  id: number;
  name?: string | null;
  description?: string | null;
  userId?: number | null;
  api?: IApi | null;
  planabonnement?: IPlanabonnement | null;
  utilisateur?: IExtendedUser | null;
}

export type NewApplication = Omit<IApplication, 'id'> & { id: null };
