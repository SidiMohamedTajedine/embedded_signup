import { Component, inject, OnInit } from '@angular/core';
import { HttpResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';
import { finalize, map } from 'rxjs/operators';

import SharedModule from 'app/shared/shared.module';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { IApi } from 'app/entities/api/api.model';
import { ApiService } from 'app/entities/api/service/api.service';
import { IPlanabonnement } from 'app/entities/planabonnement/planabonnement.model';
import { PlanabonnementService } from 'app/entities/planabonnement/service/planabonnement.service';
import { IExtendedUser } from 'app/entities/extended-user/extended-user.model';
import { ExtendedUserService } from 'app/entities/extended-user/service/extended-user.service';
import { ApplicationService } from '../service/application.service';
import { IApplication } from '../application.model';
import { ApplicationFormService, ApplicationFormGroup } from './application-form.service';

@Component({
  standalone: true,
  selector: 'jhi-application-update',
  templateUrl: './application-update.component.html',
  imports: [SharedModule, FormsModule, ReactiveFormsModule],
})
export class ApplicationUpdateComponent implements OnInit {
  isSaving = false;
  application: IApplication | null = null;

  apisSharedCollection: IApi[] = [];
  planabonnementsSharedCollection: IPlanabonnement[] = [];
  extendedUsersSharedCollection: IExtendedUser[] = [];

  protected applicationService = inject(ApplicationService);
  protected applicationFormService = inject(ApplicationFormService);
  protected apiService = inject(ApiService);
  protected planabonnementService = inject(PlanabonnementService);
  protected extendedUserService = inject(ExtendedUserService);
  protected activatedRoute = inject(ActivatedRoute);

  // eslint-disable-next-line @typescript-eslint/member-ordering
  editForm: ApplicationFormGroup = this.applicationFormService.createApplicationFormGroup();

  compareApi = (o1: IApi | null, o2: IApi | null): boolean => this.apiService.compareApi(o1, o2);

  comparePlanabonnement = (o1: IPlanabonnement | null, o2: IPlanabonnement | null): boolean =>
    this.planabonnementService.comparePlanabonnement(o1, o2);

  compareExtendedUser = (o1: IExtendedUser | null, o2: IExtendedUser | null): boolean =>
    this.extendedUserService.compareExtendedUser(o1, o2);

  ngOnInit(): void {
    this.activatedRoute.data.subscribe(({ application }) => {
      this.application = application;
      if (application) {
        this.updateForm(application);
      }

      this.loadRelationshipsOptions();
    });
  }

  previousState(): void {
    window.history.back();
  }

  save(): void {
    this.isSaving = true;
    const application = this.applicationFormService.getApplication(this.editForm);
    if (application.id !== null) {
      this.subscribeToSaveResponse(this.applicationService.update(application));
    } else {
      this.subscribeToSaveResponse(this.applicationService.create(application));
    }
  }

  protected subscribeToSaveResponse(result: Observable<HttpResponse<IApplication>>): void {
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

  protected updateForm(application: IApplication): void {
    this.application = application;
    this.applicationFormService.resetForm(this.editForm, application);

    this.apisSharedCollection = this.apiService.addApiToCollectionIfMissing<IApi>(this.apisSharedCollection, application.api);
    this.planabonnementsSharedCollection = this.planabonnementService.addPlanabonnementToCollectionIfMissing<IPlanabonnement>(
      this.planabonnementsSharedCollection,
      application.planabonnement,
    );
    this.extendedUsersSharedCollection = this.extendedUserService.addExtendedUserToCollectionIfMissing<IExtendedUser>(
      this.extendedUsersSharedCollection,
      application.utilisateur,
    );
  }

  protected loadRelationshipsOptions(): void {
    this.apiService
      .query()
      .pipe(map((res: HttpResponse<IApi[]>) => res.body ?? []))
      .pipe(map((apis: IApi[]) => this.apiService.addApiToCollectionIfMissing<IApi>(apis, this.application?.api)))
      .subscribe((apis: IApi[]) => (this.apisSharedCollection = apis));

    this.planabonnementService
      .query()
      .pipe(map((res: HttpResponse<IPlanabonnement[]>) => res.body ?? []))
      .pipe(
        map((planabonnements: IPlanabonnement[]) =>
          this.planabonnementService.addPlanabonnementToCollectionIfMissing<IPlanabonnement>(
            planabonnements,
            this.application?.planabonnement,
          ),
        ),
      )
      .subscribe((planabonnements: IPlanabonnement[]) => (this.planabonnementsSharedCollection = planabonnements));

    this.extendedUserService
      .query()
      .pipe(map((res: HttpResponse<IExtendedUser[]>) => res.body ?? []))
      .pipe(
        map((extendedUsers: IExtendedUser[]) =>
          this.extendedUserService.addExtendedUserToCollectionIfMissing<IExtendedUser>(extendedUsers, this.application?.utilisateur),
        ),
      )
      .subscribe((extendedUsers: IExtendedUser[]) => (this.extendedUsersSharedCollection = extendedUsers));
  }
}
