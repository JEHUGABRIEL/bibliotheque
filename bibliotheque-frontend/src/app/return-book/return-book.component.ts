import { Component } from '@angular/core';
import { NgFor, NgIf } from '@angular/common';
import { Borrow } from '../_model/borrow';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';

@Component({
  selector: 'app-return-book',
  standalone: true,
  imports: [NgFor, NgIf],
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent {

  borrow: Borrow[] = [];
  userId: number;
  brw: Borrow = new Borrow();

  constructor(
    private borrowService: BorrowService,
    private userAuthService: UserAuthService
  ) {
    this.userId = this.userAuthService.getUserId();
  }

  ngOnInit(): void {
    this.getBooksByUser();
  }

  private getBooksByUser() {
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe(data => {
      this.borrow = data;
    });
  }

  public returnBook(borrowId: number) {
    this.brw.borrowId = borrowId;
    this.borrowService.returnBook(this.brw).subscribe(data => {
      console.log(data);
    },
    error => console.log(error));
  }

}
