
import { Routes } from '@angular/router';
import { AdminLayout } from './shared/components/admin-layout/admin-layout';
import { AdminDashboard } from './features/admin/dashboard/admin-dashboard';
import { StatisticsComponent } from './features/statistics/statistics';
import { ServiceManagement } from './features/admin/services/service-management';

export const routes: Routes = [
  {
    path: 'admin',
    component: AdminLayout,
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      { path: 'dashboard', component: AdminDashboard },
      { path: 'reports', component: StatisticsComponent },
      { path: 'services', component: ServiceManagement },
    ],
  },
  {
    path: '**',
    redirectTo: 'admin/dashboard',
  },
];
