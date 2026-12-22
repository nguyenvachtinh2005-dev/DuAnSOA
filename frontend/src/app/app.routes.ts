import { Routes } from '@angular/router';

import { Login } from './features/auth/login/login';
import { authGuard } from './core/guards/auth-guard';

import { AdminLayout } from './shared/components/admin-layout/admin-layout';

import { AdminDashboard } from './features/admin/dashboard/admin-dashboard';
import { AccountList } from './features/admin/accounts/account-list/account-list';
import { Orders } from './features/admin/orders/orders';
import { ServiceManagement } from './features/admin/services/service-management';
import { StatisticsComponent } from './features/statistics/statistics';

export const routes: Routes = [

  {
    path: 'login',
    component: Login
  },

  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },

  {
    path: 'admin',
    component: AdminLayout,

    canActivate: [authGuard],
    canActivateChild: [authGuard],

    children: [
      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      },
      {
        path: 'dashboard',
        component: AdminDashboard
      },
      {
        path: 'accounts',
        component: AccountList
      },
      {
        path: 'orders',
        component: Orders
      },
      {
        path: 'services',
        component: ServiceManagement
      },
      {
        path: 'reports',
        component: StatisticsComponent
      }
    ]
  },

  {
    path: '**',
    redirectTo: 'login'
  }
];