import { Injectable } from '@angular/core';
import { FormGroup, FormControl, Validators } from '@angular/forms';

import { IAbonnement, NewAbonnement } from '../abonnement.model';

/**
 * A partial Type with required key is used as form input.
 */
type PartialWithRequiredKeyOf<T extends { id: unknown }> = Partial<Omit<T, 'id'>> & { id: T['id'] };

/**
 * Type for createFormGroup and resetForm argument.
 * It accepts IAbonnement for edit and NewAbonnementFormGroupInput for create.
 */
type AbonnementFormGroupInput = IAbonnement | PartialWithRequiredKeyOf<NewAbonnement>;

type AbonnementFormDefaults = Pick<NewAbonnement, 'id'>;

type AbonnementFormGroupContent = {
  id: FormControl<IAbonnement['id'] | NewAbonnement['id']>;
  aboStatut: FormControl<IAbonnement['aboStatut']>;
  aboCompteur: FormControl<IAbonnement['aboCompteur']>;
  application: FormControl<IAbonnement['application']>;
  aboUser: FormControl<IAbonnement['aboUser']>;
  aboPlan: FormControl<IAbonnement['aboPlan']>;
  whatsappPrice: FormControl<IAbonnement['whatsappPrice']>;
  smsPrice: FormControl<IAbonnement['smsPrice']>;
};

export type AbonnementFormGroup = FormGroup<AbonnementFormGroupContent>;

@Injectable({ providedIn: 'root' })
export class AbonnementFormService {
  createAbonnementFormGroup(abonnement: AbonnementFormGroupInput = { id: null }): AbonnementFormGroup {
    const abonnementRawValue = {
      ...this.getFormDefaults(),
      ...abonnement,
    };
    return new FormGroup<AbonnementFormGroupContent>({
      id: new FormControl(
        { value: abonnementRawValue.id, disabled: true },
        {
          nonNullable: true,
          validators: [Validators.required],
        },
      ),
      aboStatut: new FormControl(abonnementRawValue.aboStatut),
      aboCompteur: new FormControl(abonnementRawValue.aboCompteur),
      application: new FormControl(abonnementRawValue.application),
      aboUser: new FormControl(abonnementRawValue.aboUser),
      aboPlan: new FormControl(abonnementRawValue.aboPlan),
      whatsappPrice: new FormControl(abonnementRawValue.whatsappPrice),
      smsPrice: new FormControl(abonnementRawValue.smsPrice),
    });
  }

  getAbonnement(form: AbonnementFormGroup): IAbonnement | NewAbonnement {
    return form.getRawValue() as IAbonnement | NewAbonnement;
  }

  resetForm(form: AbonnementFormGroup, abonnement: AbonnementFormGroupInput): void {
    const abonnementRawValue = { ...this.getFormDefaults(), ...abonnement };
    form.reset(
      {
        ...abonnementRawValue,
        id: { value: abonnementRawValue.id, disabled: true },
      } as any /* cast to workaround https://github.com/angular/angular/issues/46458 */,
    );
  }

  private getFormDefaults(): AbonnementFormDefaults {
    return {
      id: null,
    };
  }
}
