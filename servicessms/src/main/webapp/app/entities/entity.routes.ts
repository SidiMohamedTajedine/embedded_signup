import { Routes } from '@angular/router';
import NavbarComponent from '../layouts/navbar/navbar.component';
import { AdminDataDeleteComponent } from './ admin-data-delete/admin-data-delete.component';
import DashbordComponent from '../Dashbord/dashbord.component';
import { ImportDetailComponent } from './contact/import-detail/import-detail.component';

const routes: Routes = [
  {
    path: 'authority',
    data: { pageTitle: 'migrationApp.adminAuthority.home.title' },
    loadChildren: () => import('./admin/authority/authority.routes'),
  },
  {
    path: 'entitedetest',
    data: { pageTitle: 'migrationApp.entitedetest.home.title' },
    loadChildren: () => import('./entitedetest/entitedetest.routes'),
  },
  {
    path: 'detail-import/:bulkId',
    data: { pageTitle: 'migrationApp.entitedetest.home.title' },
    component: ImportDetailComponent,
  },
  {
    path: 'send-sms',
    data: { pageTitle: 'home.title' },
    loadChildren: () => import('./send-sms/send-sms.routes'),
  },
  {
    path: 'delete',
    data: { pageTitle: 'home.title' },
    component: AdminDataDeleteComponent,
  },
  {
    path: 'send-whatsapp',
    data: { pageTitle: 'home.title' },
    loadChildren: () => import('./send-whatsapp/send-whatsapp.routes'),
  },
  {
    path: 'template',
    data: { pageTitle: 'home.title' },
    loadChildren: () => import('./template/template.routes'),
  },
  {
    path: 'application',
    data: { pageTitle: 'migrationApp.application.home.title' },
    loadChildren: () => import('./application/application.routes'),
  },
  {
    path: 'tokens-app',
    data: { pageTitle: 'migrationApp.tokensApp.home.title' },
    loadChildren: () => import('./tokens-app/tokens-app.routes'),
  },

  {
    path: 'company',
    data: { pageTitle: 'migrationApp.company.home.title' },
    loadChildren: () => import('./company/company.routes'),
  },

  {
    path: 'dialogue',
    data: { pageTitle: 'migrationApp.dialogue.home.title' },
    loadChildren: () => import('./dialogue/dialogue.routes'),
  },
  {
    path: 'contact',
    data: { pageTitle: 'home.title' },
    loadChildren: () => import('./contact/contact.routes'),
  },
  {
    path: 'sapi',
    data: { pageTitle: 'migrationApp.api.home.title' },
    loadChildren: () => import('./api/api.routes'),
  },
  {
    path: 'groupe',
    data: { pageTitle: 'home.title' },
    loadChildren: () => import('./groupe/groupe.routes'),
  },
  {
    path: 'groupedecontact',
    data: { pageTitle: 'migrationApp.groupedecontact.home.title' },
    loadChildren: () => import('./groupedecontact/groupedecontact.routes'),
  },
  {
    path: 'user-service',
    data: { pageTitle: 'migrationApp.userService.home.title' },
    loadChildren: () => import('./user-service/user-service.routes'),
  },
  {
    path: 'user-token-api',
    data: { pageTitle: 'migrationApp.userTokenApi.home.title' },
    loadChildren: () => import('./user-token-api/user-token-api.routes'),
  },
  {
    path: 'conversation',
    data: { pageTitle: 'migrationApp.conversation.home.title' },
    loadChildren: () => import('./conversation/conversation.routes'),
  },
  {
    path: 'participant',
    data: { pageTitle: 'migrationApp.participant.home.title' },
    loadChildren: () => import('./participant/participant.routes'),
  },
  {
    path: 'choix',
    data: { pageTitle: 'migrationApp.choix.home.title' },
    loadChildren: () => import('./choix/choix.routes'),
  },
  {
    path: 'question',
    data: { pageTitle: 'migrationApp.question.home.title' },
    loadChildren: () => import('./question/question.routes'),
  },
  {
    path: 'reponse',
    data: { pageTitle: 'migrationApp.reponse.home.title' },
    loadChildren: () => import('./reponse/reponse.routes'),
  },
  {
    path: 'otp-storage',
    data: { pageTitle: 'migrationApp.oTPStorage.home.title' },
    loadChildren: () => import('./otp-storage/otp-storage.routes'),
  },
  {
    path: 'abonnement',
    data: { pageTitle: 'migrationApp.abonnement.home.title' },
    loadChildren: () => import('./abonnement/abonnement.routes'),
  },
  {
    path: 'planabonnement',
    data: { pageTitle: 'migrationApp.planabonnement.home.title' },
    loadChildren: () => import('./planabonnement/planabonnement.routes'),
  },
  {
    path: 'extended-user',
    data: { pageTitle: 'migrationApp.extendedUser.home.title' },
    loadChildren: () => import('./extended-user/extended-user.routes'),
  },
  {
    path: 'service',
    data: { pageTitle: 'migrationApp.service.home.title' },
    loadChildren: () => import('./service/service.routes'),
  },
  {
    path: 'fileextrait',
    data: { pageTitle: 'migrationApp.fileextrait.home.title' },
    loadChildren: () => import('./fileextrait/fileextrait.routes'),
  },
  {
    path: 'customer',
    data: { pageTitle: 'migrationApp.customer.home.title' },
    loadChildren: () => import('./customer/customer.routes'),
  },
  {
    path: 'referentiel',
    data: { pageTitle: 'migrationApp.referentiel.home.title' },
    loadChildren: () => import('./referentiel/referentiel.routes'),
  },
  /* jhipster-needle-add-entity-route - JHipster will add entity modules routes here */
];

export default routes;
