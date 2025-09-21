import { Routes } from '@angular/router';

import { UserRouteAccessService } from 'app/core/auth/user-route-access.service';
import { TemplateListComponent } from './list/template-list.component';
import { TemplateCreateComponent } from './create/template-create.component';
import { TemplateDetailComponent } from './detail/template-detail.component';
import templateResolve from './routes/template-routing-resolve.service';
import { TemplateRendererComponent } from './detailMessage/template-renderer.component';

const templateAppRoute: Routes = [
  {
    path: '',
    component: TemplateListComponent,
    data: {},
    canActivate: [UserRouteAccessService],
  },

  {
    path: ':id/view',
    component: TemplateDetailComponent,
    resolve: {
      tokensApp: templateResolve,
    },
    canActivate: [UserRouteAccessService],
  },
  {
    path: 'new',
    component: TemplateCreateComponent,
    resolve: {
      tokensApp: templateResolve,
    },
    canActivate: [UserRouteAccessService],
  },
  {
    path: ':id/edit',
    component: TemplateCreateComponent,
    resolve: {
      tokensApp: templateResolve,
    },
    canActivate: [UserRouteAccessService],
  },
];

export default templateAppRoute;
