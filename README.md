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


Practicum 3:
E3: Making auditing mandatory

The goal is for created_by and last_modified_by to never be empty. This takes two releases.

Release 1 (V4): Books with no user get 'unknown'. The app also writes 'unknown' when nobody is
logged in, so it stops saving empty values. The columns can still be empty for now.

Release 2 (V5): This goes out only after every running copy of the app is on Release 1. It fills in
anything that was missed, then adds the NOT NULL rule.

Both, during a rolling upgrade, old and new copies of the app run at the same
time and share one database. The old copies don't fill in these columns. If the "NOT NULL" rule were
already there, every book they tried to add would fail. With two releases, the rule is only added
once every copy follows it.

The test from Step 16.2 expected null for a book saved without a login. It now expects 'unknown'.


