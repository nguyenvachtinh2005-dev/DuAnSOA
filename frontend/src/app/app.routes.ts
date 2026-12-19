
import { Routes } from '@angular/router';
import { AdminLayout } from './shared/components/admin-layout/admin-layout';
import { AdminDashboard } from './features/admin/dashboard/admin-dashboard';
import { StatisticsComponent } from './features/statistics/statistics';
import { ServiceManagement } from './features/admin/services/service-management';
import { Orders } from './features/admin/orders/orders';

export const routes: Routes = [
  {
    path: 'admin',
    component: AdminLayout,
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AdminDashboard },
      { path: 'reports', component: StatisticsComponent },
      { path: 'services', component: ServiceManagement },
      { path: 'orders', component: Orders },
    ],
  },
  {
    path: '**',
    redirectTo: 'admin/dashboard',
  },
];
