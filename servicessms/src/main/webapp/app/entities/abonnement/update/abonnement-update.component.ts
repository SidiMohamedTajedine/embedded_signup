import { Component, inject, OnInit } from '@angular/core';
import { HttpResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';
import { finalize, map } from 'rxjs/operators';

import SharedModule from 'app/shared/shared.module';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { IApplication } from 'app/entities/application/application.model';
import { ApplicationService } from 'app/entities/application/service/application.service';
import { IExtendedUser } from 'app/entities/extended-user/extended-user.model';
import { ExtendedUserService } from 'app/entities/extended-user/service/extended-user.service';
import { IPlanabonnement } from 'app/entities/planabonnement/planabonnement.model';
import { PlanabonnementService } from 'app/entities/planabonnement/service/planabonnement.service';
import { AbonnementService } from '../service/abonnement.service';
import { IAbonnement } from '../abonnement.model';
import { AbonnementFormService, AbonnementFormGroup } from './abonnement-form.service';

@Component({
  standalone: true,
  selector: 'jhi-abonnement-update',
  templateUrl: './abonnement-update.component.html',
  imports: [SharedModule, FormsModule, ReactiveFormsModule],
})
export class AbonnementUpdateComponent implements OnInit {
  isSaving = false;
  abonnement: IAbonnement | null = null;

  applicationsSharedCollection: IApplication[] = [];
  extendedUsersSharedCollection: IExtendedUser[] = [];
  planabonnementsSharedCollection: IPlanabonnement[] = [];

  protected abonnementService = inject(AbonnementService);
  protected abonnementFormService = inject(AbonnementFormService);
  protected applicationService = inject(ApplicationService);
  protected extendedUserService = inject(ExtendedUserService);
  protected planabonnementService = inject(PlanabonnementService);
  protected activatedRoute = inject(ActivatedRoute);

  // eslint-disable-next-line @typescript-eslint/member-ordering
  editForm: AbonnementFormGroup = this.abonnementFormService.createAbonnementFormGroup();

  compareApplication = (o1: IApplication | null, o2: IApplication | null): boolean => this.applicationService.compareApplication(o1, o2);

  compareExtendedUser = (o1: IExtendedUser | null, o2: IExtendedUser | null): boolean =>
    this.extendedUserService.compareExtendedUser(o1, o2);

  comparePlanabonnement = (o1: IPlanabonnement | null, o2: IPlanabonnement | null): boolean =>
    this.planabonnementService.comparePlanabonnement(o1, o2);

  ngOnInit(): void {
    this.activatedRoute.data.subscribe(({ abonnement }) => {
      this.abonnement = abonnement;
      if (abonnement) {
        this.updateForm(abonnement);
      }

      this.loadRelationshipsOptions();
    });
  }

  previousState(): void {
    window.history.back();
  }

  save(): void {
    this.isSaving = true;
    const abonnement = this.abonnementFormService.getAbonnement(this.editForm);
    if (abonnement.id !== null) {
      this.subscribeToSaveResponse(this.abonnementService.update(abonnement));
    } else {
      this.subscribeToSaveResponse(this.abonnementService.create(abonnement));
    }
  }

  protected subscribeToSaveResponse(result: Observable<HttpResponse<IAbonnement>>): void {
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

  protected updateForm(abonnement: IAbonnement): void {
    this.abonnement = abonnement;
    this.abonnementFormService.resetForm(this.editForm, abonnement);

    this.applicationsSharedCollection = this.applicationService.addApplicationToCollectionIfMissing<IApplication>(
      this.applicationsSharedCollection,
      abonnement.application,
    );
    this.extendedUsersSharedCollection = this.extendedUserService.addExtendedUserToCollectionIfMissing<IExtendedUser>(
      this.extendedUsersSharedCollection,
      abonnement.aboUser,
    );
    this.planabonnementsSharedCollection = this.planabonnementService.addPlanabonnementToCollectionIfMissing<IPlanabonnement>(
      this.planabonnementsSharedCollection,
      abonnement.aboPlan,
    );
  }

  protected loadRelationshipsOptions(): void {
    this.applicationService
      .query()
      .pipe(map((res: HttpResponse<IApplication[]>) => res.body ?? []))
      .pipe(
        map((applications: IApplication[]) =>
          this.applicationService.addApplicationToCollectionIfMissing<IApplication>(applications, this.abonnement?.application),
        ),
      )
      .subscribe((applications: IApplication[]) => (this.applicationsSharedCollection = applications));

    this.extendedUserService
      .query()
      .pipe(map((res: HttpResponse<IExtendedUser[]>) => res.body ?? []))
      .pipe(
        map((extendedUsers: IExtendedUser[]) =>
          this.extendedUserService.addExtendedUserToCollectionIfMissing<IExtendedUser>(extendedUsers, this.abonnement?.aboUser),
        ),
      )
      .subscribe((extendedUsers: IExtendedUser[]) => (this.extendedUsersSharedCollection = extendedUsers));

    this.planabonnementService
      .query()
      .pipe(map((res: HttpResponse<IPlanabonnement[]>) => res.body ?? []))
      .pipe(
        map((planabonnements: IPlanabonnement[]) =>
          this.planabonnementService.addPlanabonnementToCollectionIfMissing<IPlanabonnement>(planabonnements, this.abonnement?.aboPlan),
        ),
      )
      .subscribe((planabonnements: IPlanabonnement[]) => (this.planabonnementsSharedCollection = planabonnements));
  }
}
