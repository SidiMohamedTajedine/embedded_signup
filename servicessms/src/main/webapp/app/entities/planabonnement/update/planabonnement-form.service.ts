import { Injectable } from '@angular/core';
import { FormGroup, FormControl, Validators } from '@angular/forms';

import { IPlanabonnement, NewPlanabonnement } from '../planabonnement.model';

/**
 * A partial Type with required key is used as form input.
 */
type PartialWithRequiredKeyOf<T extends { id: unknown }> = Partial<Omit<T, 'id'>> & { id: T['id'] };

/**
 * Type for createFormGroup and resetForm argument.
 * It accepts IPlanabonnement for edit and NewPlanabonnementFormGroupInput for create.
 */
type PlanabonnementFormGroupInput = IPlanabonnement | PartialWithRequiredKeyOf<NewPlanabonnement>;

type PlanabonnementFormDefaults = Pick<NewPlanabonnement, 'id'>;

type PlanabonnementFormGroupContent = {
  id: FormControl<IPlanabonnement['id'] | NewPlanabonnement['id']>;
  abpPrix: FormControl<IPlanabonnement['abpPrix']>;
  abpNbrAcces: FormControl<IPlanabonnement['abpNbrAcces']>;
  abpSevice: FormControl<IPlanabonnement['abpSevice']>;
  abptype: FormControl<IPlanabonnement['abptype']>;
};

export type PlanabonnementFormGroup = FormGroup<PlanabonnementFormGroupContent>;

@Injectable({ providedIn: 'root' })
export class PlanabonnementFormService {
  createPlanabonnementFormGroup(planabonnement: PlanabonnementFormGroupInput = { id: null }): PlanabonnementFormGroup {
    const planabonnementRawValue = {
      ...this.getFormDefaults(),
      ...planabonnement,
    };
    return new FormGroup<PlanabonnementFormGroupContent>({
      id: new FormControl(
        { value: planabonnementRawValue.id, disabled: true },
        {
          nonNullable: true,
          validators: [Validators.required],
        },
      ),
      abpPrix: new FormControl(planabonnementRawValue.abpPrix),
      abpNbrAcces: new FormControl(planabonnementRawValue.abpNbrAcces),
      abpSevice: new FormControl(planabonnementRawValue.abpSevice),
      abptype: new FormControl(planabonnementRawValue.abptype),
    });
  }

  getPlanabonnement(form: PlanabonnementFormGroup): IPlanabonnement | NewPlanabonnement {
    return form.getRawValue() as IPlanabonnement | NewPlanabonnement;
  }

  resetForm(form: PlanabonnementFormGroup, planabonnement: PlanabonnementFormGroupInput): void {
    const planabonnementRawValue = { ...this.getFormDefaults(), ...planabonnement };
    form.reset(
      {
        ...planabonnementRawValue,
        id: { value: planabonnementRawValue.id, disabled: true },
      } as any /* cast to workaround https://github.com/angular/angular/issues/46458 */,
    );
  }

  private getFormDefaults(): PlanabonnementFormDefaults {
    return {
      id: null,
    };
  }
}
