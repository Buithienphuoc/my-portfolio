import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./pages/home/home').then(m => m.HomePage) },
  { path: 'projects', loadComponent: () => import('./pages/projects/projects').then(m => m.ProjectsPage) },
  { path: 'projects/:slug', loadComponent: () => import('./pages/project-detail/project-detail').then(m => m.ProjectDetailPage) },
  { path: 'posts', loadComponent: () => import('./pages/posts/posts').then(m => m.PostsPage) },
  { path: 'posts/:slug', loadComponent: () => import('./pages/post-detail/post-detail').then(m => m.PostDetailPage) },
  { path: 'hobbies', loadComponent: () => import('./pages/hobbies/hobbies').then(m => m.HobbiesPage) },
  { path: 'mailbox', loadComponent: () => import('./pages/mailbox/mailbox').then(m => m.MailboxPage) },
  { path: 'admin', loadComponent: () => import('./pages/admin/admin').then(m => m.AdminPage) },
  { path: '**', loadComponent: () => import('./pages/not-found/not-found').then(m => m.NotFoundPage) },
];
