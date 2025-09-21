import { Injectable } from '@angular/core';
import { FormGroup, FormControl, Validators } from '@angular/forms';

import { IExtendedUser, NewExtendedUser } from '../extended-user.model';

/**
 * A partial Type with required key is used as form input.
 */
type PartialWithRequiredKeyOf<T extends { id: unknown }> = Partial<Omit<T, 'id'>> & { id: T['id'] };

/**
 * Type for createFormGroup and resetForm argument.
 * It accepts IExtendedUser for edit and NewExtendedUserFormGroupInput for create.
 */
type ExtendedUserFormGroupInput = IExtendedUser | PartialWithRequiredKeyOf<NewExtendedUser>;

type ExtendedUserFormDefaults = Pick<NewExtendedUser, 'id'>;

type ExtendedUserFormGroupContent = {
  id: FormControl<IExtendedUser['id'] | NewExtendedUser['id']>;
  address: FormControl<IExtendedUser['address']>;
  extuser: FormControl<IExtendedUser['extuser']>;
};

export type ExtendedUserFormGroup = FormGroup<ExtendedUserFormGroupContent>;

@Injectable({ providedIn: 'root' })
export class ExtendedUserFormService {
  createExtendedUserFormGroup(extendedUser: ExtendedUserFormGroupInput = { id: null }): ExtendedUserFormGroup {
    const extendedUserRawValue = {
      ...this.getFormDefaults(),
      ...extendedUser,
    };
    return new FormGroup<ExtendedUserFormGroupContent>({
      id: new FormControl(
        { value: extendedUserRawValue.id, disabled: true },
        {
          nonNullable: true,
          validators: [Validators.required],
        },
      ),
      address: new FormControl(extendedUserRawValue.address),
      extuser: new FormControl(extendedUserRawValue.extuser),
    });
  }

  getExtendedUser(form: ExtendedUserFormGroup): IExtendedUser | NewExtendedUser {
    return form.getRawValue() as IExtendedUser | NewExtendedUser;
  }

  resetForm(form: ExtendedUserFormGroup, extendedUser: ExtendedUserFormGroupInput): void {
    const extendedUserRawValue = { ...this.getFormDefaults(), ...extendedUser };
    form.reset(
      {
        ...extendedUserRawValue,
        id: { value: extendedUserRawValue.id, disabled: true },
      } as any /* cast to workaround https://github.com/angular/angular/issues/46458 */,
    );
  }

  private getFormDefaults(): ExtendedUserFormDefaults {
    return {
      id: null,
    };
  }
}
