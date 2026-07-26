create table shelf_books (
    shelf_id bigint not null references shelves(id) on delete cascade,
    book_id bigint not null references books(id) on delete cascade,
    primary key (shelf_id, book_id)
);

create index idx_shelf_books_shelf_id on shelf_books(shelf_id);
create index idx_shelf_books_book_id on shelf_books(book_id);
