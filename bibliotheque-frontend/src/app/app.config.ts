import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter, Routes } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';

import { BookDetailsComponent } from './book-details/book-details.component';
import { BooksListComponent } from './books-list/books-list.component';
import { BorrowBookComponent } from './borrow-book/borrow-book.component';
import { CreateBookComponent } from './create-book/create-book.component';
import { ForbiddenComponent } from './forbidden/forbidden.component';
import { HomeComponent } from './home/home.component';
import { LoginComponent } from './login/login.component';
import { RegistrationComponent } from './registration/registration.component';
import { ReturnBookComponent } from './return-book/return-book.component';
import { UpdateBookComponent } from './update-book/update-book.component';
import { UpdateUserComponent } from './update-user/update-user.component';
import { UserDetailsComponent } from './user-details/user-details.component';
import { UsersListComponent } from './users-list/users-list.component';
import { authGuard } from './_auth/auth.guard';
import { authInterceptor } from './_auth/auth.interceptor';

const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'login', component: LoginComponent },
  { path: 'forbidden', component: ForbiddenComponent },
  { path: 'books', component: BooksListComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'create-book', component: CreateBookComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'update-book/:bookId', component: UpdateBookComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'book-details/:bookId', component: BookDetailsComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'users', component: UsersListComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'register-user', component: RegistrationComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'user-details/:userId', component: UserDetailsComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'update-user/:userId', component: UpdateUserComponent, canActivate: [authGuard], data: { roles: ['Admin'] } },
  { path: 'borrow-book', component: BorrowBookComponent, canActivate: [authGuard], data: { roles: ['User'] } },
  { path: 'return-book', component: ReturnBookComponent, canActivate: [authGuard], data: { roles: ['User'] } },
];

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
  ]
};
