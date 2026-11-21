// src/app/app.module.ts

import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { ReactiveFormsModule, FormsModule } from '@angular/forms';

// Angular Material
import { MatToolbarModule }   from '@angular/material/toolbar';
import { MatButtonModule }    from '@angular/material/button';
import { MatIconModule }      from '@angular/material/icon';
import { MatCardModule }      from '@angular/material/card';
import { MatInputModule }     from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule }    from '@angular/material/select';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatNativeDateModule } from '@angular/material/core';
import { MatChipsModule }     from '@angular/material/chips';
import { MatDialogModule }    from '@angular/material/dialog';
import { MatSnackBarModule }  from '@angular/material/snack-bar';
import { MatTableModule }     from '@angular/material/table';
import { MatPaginatorModule } from '@angular/material/paginator';
import { MatSortModule }      from '@angular/material/sort';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule }   from '@angular/material/tooltip';
import { MatMenuModule }      from '@angular/material/menu';
import { MatBadgeModule }     from '@angular/material/badge';
import { MatDividerModule }   from '@angular/material/divider';

// Angular CDK (Drag and Drop pour le Kanban)
import { DragDropModule } from '@angular/cdk/drag-drop';

// Chart.js

// Routing
import { AppRoutingModule } from './app-routing.module';

// Composant racine
import { AppComponent } from './app.component';

// Interceptor JWT (Sprint 1)
import { JwtInterceptor } from './core/interceptors/jwt.interceptor';
import { RouterModule } from '@angular/router';

@NgModule({
  declarations: [],
  imports: [
    BrowserAnimationsModule,   // requis par Angular Material
    HttpClientModule,          // requis par les services HTTP
    ReactiveFormsModule,       // requis par les formulaires
    FormsModule,
    AppRoutingModule,
    RouterModule,

    // Angular Material
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    MatInputModule,
    MatFormFieldModule,
    MatSelectModule,
    MatDatepickerModule,
    MatNativeDateModule,
    MatChipsModule,
    MatDialogModule,
    MatSnackBarModule,
    MatTableModule,
    MatPaginatorModule,
    MatSortModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
    MatMenuModule,
    MatBadgeModule,
    MatDividerModule,

    // CDK Drag and Drop
    DragDropModule,

    // Chart.js
  ],
  providers: []
})
export class AppModule {}
