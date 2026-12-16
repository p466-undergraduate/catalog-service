Catalog Service
[![Commit Stage](https://github.com/p466-undergraduate/catalog-service/actions/workflows/commit-stage.yml/badge.svg)](https://github.com/p466-undergraduate/catalog-service/actions/workflows/commit-stage.yml)

Practicum 2 exercises

E1: Publisher column

`V2__Add_publisher_column.sql` adds a nullable publisher column, and publisher is an optional
field in Book.

Why it must be nullable in this release. Books already in the table have no publisher, so adding
a NOT NULL column without a default would fail. Also, during a rolling deployment, instances of the
old version keep running against the new schema. Their INSERT statements do not mention publisher,
so a NOT NULL constraint would make every book they add fail.

 Release A: The database does not require release a. Add @NotBlank to publisher, so every 
 new or edited book has one. Existing rows without 
 a publisher can still be read. The
 column stays nullable, so instances of the current version keep working during the rollout.

 Release B: Database requires release b. A new migration fills the remaining empty publishers, 
 including any written by old instances during the Release A rollout, and then sets the column 
 to NOT NULL. Release A instances still running during this rollout are safe, because they always 
 write a publisher.

 E2: Search by author

GET /books?author=Lyra Silverstar returns the books by that author. It uses the derived query
findByAuthor, which matches the full name exactly, including case. An author with no books returns
200 and an empty list, because the search worked and found nothing. Without the parameter,
GET /books still returns every book.


http :9001/books author=="Lyra Silverstar"
