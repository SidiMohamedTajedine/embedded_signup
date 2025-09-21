import { Component, inject, OnInit } from '@angular/core';
import { HttpResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';
import { finalize, map } from 'rxjs/operators';

import SharedModule from 'app/shared/shared.module';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { IService } from 'app/entities/service/service.model';
import { ServiceService } from 'app/entities/service/service/service.service';
import { IReferentiel } from 'app/entities/referentiel/referentiel.model';
import { ReferentielService } from 'app/entities/referentiel/service/referentiel.service';
import { PlanabonnementService } from '../service/planabonnement.service';
import { IPlanabonnement } from '../planabonnement.model';
import { PlanabonnementFormService, PlanabonnementFormGroup } from './planabonnement-form.service';

@Component({
  standalone: true,
  selector: 'jhi-planabonnement-update',
  templateUrl: './planabonnement-update.component.html',
  imports: [SharedModule, FormsModule, ReactiveFormsModule],
})
export class PlanabonnementUpdateComponent implements OnInit {
  isSaving = false;
  planabonnement: IPlanabonnement | null = null;

  servicesSharedCollection: IService[] = [];
  referentielsSharedCollection: IReferentiel[] = [];

  protected planabonnementService = inject(PlanabonnementService);
  protected planabonnementFormService = inject(PlanabonnementFormService);
  protected serviceService = inject(ServiceService);
  protected referentielService = inject(ReferentielService);
  protected activatedRoute = inject(ActivatedRoute);

  // eslint-disable-next-line @typescript-eslint/member-ordering
  editForm: PlanabonnementFormGroup = this.planabonnementFormService.createPlanabonnementFormGroup();

  compareService = (o1: IService | null, o2: IService | null): boolean => this.serviceService.compareService(o1, o2);

  compareReferentiel = (o1: IReferentiel | null, o2: IReferentiel | null): boolean => this.referentielService.compareReferentiel(o1, o2);

  ngOnInit(): void {
    this.activatedRoute.data.subscribe(({ planabonnement }) => {
      this.planabonnement = planabonnement;
      if (planabonnement) {
        this.updateForm(planabonnement);
      }

      this.loadRelationshipsOptions();
    });
  }

  previousState(): void {
    window.history.back();
  }

  save(): void {
    this.isSaving = true;
    const planabonnement = this.planabonnementFormService.getPlanabonnement(this.editForm);
    if (planabonnement.id !== null) {
      this.subscribeToSaveResponse(this.planabonnementService.update(planabonnement));
    } else {
      this.subscribeToSaveResponse(this.planabonnementService.create(planabonnement));
    }
  }

  protected subscribeToSaveResponse(result: Observable<HttpResponse<IPlanabonnement>>): void {
    result.pipe(finalize(() => this.onSaveFinalize())).subscribe({
      next: () => this.onSaveSuccess(),
      error: () => this.onSaveError(),
    });
  }

  protected onSaveSuccess(): void {
    this.previousState();
  }

  protected onSaveError(): void {
    // Api for inheritance.
  }

  protected onSaveFinalize(): void {
    this.isSaving = false;
  }

  protected updateForm(planabonnement: IPlanabonnement): void {
    this.planabonnement = planabonnement;
    this.planabonnementFormService.resetForm(this.editForm, planabonnement);

    this.servicesSharedCollection = this.serviceService.addServiceToCollectionIfMissing<IService>(
      this.servicesSharedCollection,
      planabonnement.abpSevice,
    );
    this.referentielsSharedCollection = this.referentielService.addReferentielToCollectionIfMissing<IReferentiel>(
      this.referentielsSharedCollection,
      planabonnement.abptype,
    );
  }

  protected loadRelationshipsOptions(): void {
    this.serviceService
      .query()
      .pipe(map((res: HttpResponse<IService[]>) => res.body ?? []))
      .pipe(
        map((services: IService[]) =>
          this.serviceService.addServiceToCollectionIfMissing<IService>(services, this.planabonnement?.abpSevice),
        ),
      )
      .subscribe((services: IService[]) => (this.servicesSharedCollection = services));

    this.referentielService
      .query()
      .pipe(map((res: HttpResponse<IReferentiel[]>) => res.body ?? []))
      .pipe(
        map((referentiels: IReferentiel[]) =>
          this.referentielService.addReferentielToCollectionIfMissing<IReferentiel>(referentiels, this.planabonnement?.abptype),
        ),
      )
      .subscribe((referentiels: IReferentiel[]) => (this.referentielsSharedCollection = referentiels));
  }
}
