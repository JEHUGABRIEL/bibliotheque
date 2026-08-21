import { Component } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { NgFor, NgIf } from '@angular/common';
import { Borrow } from '../_model/borrow';
import { Users } from '../_model/users';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-user-details',
  standalone: true,
  imports: [NgFor, NgIf],
  templateUrl: './user-details.component.html',
  styleUrls: ['./user-details.component.css']
})
export class UserDetailsComponent {

  id!: number;
  borrow: Borrow[] = [];
  user: Users = new Users();

  constructor(private route: ActivatedRoute,
    private borrowService: BorrowService,
    public userService: UsersService
  ) { }

  ngOnInit(): void {
    this.id = this.route.snapshot.params['userId'];
    this.userService.getUserById(this.id).subscribe( data => {
      this.user = data;
    });

    this.getBorrowedByUser(this.id);
  }

  private getBorrowedByUser(userId: number) {
    this.borrowService.getBooksBorrowedByUser(userId).subscribe(data => {
      this.borrow = data;
    });
  }

}
