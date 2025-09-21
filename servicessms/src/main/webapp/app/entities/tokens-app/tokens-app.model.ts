import dayjs from 'dayjs/esm';
import { IApplication } from 'app/entities/application/application.model';

export interface ITokensApp {
  id: number;
  dateExpiration?: dayjs.Dayjs | null;
  token?: string | null;
  application?: IApplication | null;
}

export type NewTokensApp = Omit<ITokensApp, 'id'> & { id: null };
