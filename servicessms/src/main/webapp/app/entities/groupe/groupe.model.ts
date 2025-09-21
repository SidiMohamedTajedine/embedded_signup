import { IExtendedUser } from 'app/entities/extended-user/extended-user.model';

export interface IGroupe {
  id: number;
  grotitre?: string | null;
  user?: string | null;
  extendedUser?: IExtendedUser | null;
}

export type NewGroupe = Omit<IGroupe, 'id'> & { id: null };
