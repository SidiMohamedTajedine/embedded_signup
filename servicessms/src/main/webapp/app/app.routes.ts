import { Routes } from '@angular/router';

import { Authority } from 'app/config/authority.constants';
import { UserRouteAccessService } from 'app/core/auth/user-route-access.service';
import { errorRoute } from './layouts/error/error.route';

import HomeComponent from './home/home.component';
import NavbarComponent from './layouts/navbar/navbar.component';
import LoginComponent from './login/login.component';
import { AbonnementComponent } from './entities/abonnement/list/abonnement.component';
import DashbordComponent from './Dashbord/dashbord.component';
import { ConfigComponent } from './entities/config/config.component';
import { ConversationsComponent } from './entities/conversations/conversations.component';
import { ConfigAdminComponent } from './entities/confAdmin/config-admin.component';
import { EmbededSignupComponent } from './entities/config/test_embed_signup/embeded-signup/embeded-signup.component';
import { CallComponent } from './entities/config/call/call/call.component';

const routes: Routes = [
  {
    path: '',
    component: HomeComponent,
    title: 'home.title',
  },
  {
    path: 'config',
    component: ConfigComponent,
    data: {
      authorities: [Authority.ADMIN, Authority.PARTNER],
    },
    title: 'home.title',
    canActivate: [UserRouteAccessService],
  },
  {
    path: 'embeded-signup',
    component: EmbededSignupComponent,
    title: "embeded-sign-up",
  },
  {
    path: 'call',
    component: CallComponent,
    title: "call",
  },
  {
    path: 'conversations',
    component: ConversationsComponent,
    data: {
      authorities: [Authority.ADMIN, Authority.PARTNER],
    },
    title: 'home.title',
    canActivate: [UserRouteAccessService],
  },
  {
    path: 'config-admin',
    component: ConfigAdminComponent,
    data: {
      authorities: [Authority.ADMIN],
    },
    title: 'home.title',
    canActivate: [UserRouteAccessService],
  },
  {
    path: 'dashbord',
    component: DashbordComponent,
    data: {
      authorities: [Authority.ADMIN, Authority.PARTNER],
    },
    title: 'home.title',
    canActivate: [UserRouteAccessService],
  },

  {
    path: '',
    component: NavbarComponent,
    outlet: 'navbar',
  },
  {
    path: 'admin',
    data: {
      authorities: [Authority.ADMIN],
    },
    canActivate: [UserRouteAccessService],
    loadChildren: () => import('./admin/admin.routes'),
  },
  {
    path: 'account',
    loadChildren: () => import('./account/account.route'),
  },
  {
    path: 'login',
    component: LoginComponent,
    title: 'login.title',
  },
  {
    path: '',
    loadChildren: () => import(`./entities/entity.routes`),
  },

  ...errorRoute,
];

export default routes;
