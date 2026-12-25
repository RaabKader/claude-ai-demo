import { Component, OnInit } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { PageEvent } from '@angular/material/paginator';
import { forkJoin } from 'rxjs';
import { Person } from '../../../core/models/person.model';
import { Address } from '../../../core/models/address.model';
import { JobFunction } from '../../../core/models/function.model';
import { PersonService } from '../../../core/services/person.service';
import { AddressService } from '../../../core/services/address.service';
import { JobFunctionService } from '../../../core/services/function.service';
import { PersonFormDialogComponent } from '../person-form-dialog/person-form-dialog.component';

@Component({
  selector: 'app-person-list',
  templateUrl: './person-list.component.html',
  styleUrls: ['./person-list.component.scss']
})
export class PersonListComponent implements OnInit {
  displayedColumns = ['firstName', 'lastName', 'email', 'phone', 'address', 'function', 'actions'];
  pageSizeOptions = [10, 20, 50, 100];

  persons: Person[] = [];
  addresses: Address[] = [];
  functions: JobFunction[] = [];

  totalElements = 0;
  pageIndex = 0;
  pageSize = 20;

  loading = false;

  constructor(
    private personService: PersonService,
    private addressService: AddressService,
    private functionService: JobFunctionService,
    private dialog: MatDialog,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.loadReferenceData();
    this.loadPersons();
  }

  /** Loads the current page of persons from the backend. */
  loadPersons(): void {
    this.loading = true;
    this.personService
      .getPage({ page: this.pageIndex, size: this.pageSize, sort: 'lastName,asc' })
      .subscribe({
        next: (result) => {
          this.persons = result.content;
          this.totalElements = result.totalElements;
          this.loading = false;
        },
        error: () => {
          this.snackBar.open('Failed to load persons', 'Close', { duration: 3000 });
          this.loading = false;
        }
      });
  }

  onPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadPersons();
  }

  /** Addresses and functions are loaded once — they populate the create/edit dialogs. */
  private loadReferenceData(): void {
    forkJoin({
      addresses: this.addressService.getAll(),
      functions: this.functionService.getAll()
    }).subscribe({
      next: ({ addresses, functions }) => {
        this.addresses = addresses;
        this.functions = functions;
      },
      error: () => this.snackBar.open('Failed to load reference data', 'Close', { duration: 3000 })
    });
  }

  openCreate(): void {
    const ref = this.dialog.open(PersonFormDialogComponent, {
      width: '550px',
      data: { person: null, addresses: this.addresses, functions: this.functions }
    });
    ref.afterClosed().subscribe(result => { if (result) this.loadPersons(); });
  }

  openEdit(person: Person): void {
    const ref = this.dialog.open(PersonFormDialogComponent, {
      width: '550px',
      data: { person, addresses: this.addresses, functions: this.functions }
    });
    ref.afterClosed().subscribe(result => { if (result) this.loadPersons(); });
  }

  delete(person: Person): void {
    if (!confirm(`Delete "${person.firstName} ${person.lastName}"?`)) return;
    this.personService.delete(person.id).subscribe({
      next: () => { this.snackBar.open('Person deleted', 'Close', { duration: 2000 }); this.loadPersons(); },
      error: () => this.snackBar.open('Delete failed', 'Close', { duration: 3000 })
    });
  }
}
