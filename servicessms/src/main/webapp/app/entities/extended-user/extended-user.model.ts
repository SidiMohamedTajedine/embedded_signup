import { IUser } from 'app/entities/user/user.model';

export interface IExtendedUser {
  id: number;
  address?: string | null;
  extuser?: Pick<IUser, 'id' | 'login'> | null;
}

export type NewExtendedUser = Omit<IExtendedUser, 'id'> & { id: null };
