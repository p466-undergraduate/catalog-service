http POST :9001/books isbn=1234567891 title="Northern Lights" 
author="Lyra Silverstar" price:=9.90
POST 201

http POST :9001/books isbn=1234567891 title="Northern Lights" 
author="Lyra Silverstar" price:=9.90
x2 POST 422

http POST :9001/books isbn=123ABC456Z title="" author="Jon Snow" price:=9.90
POST 400

http :9001/books
GET /books 200

http :9001/books/1234567891
GET /books/{isbn} 200

http :9001/books/9999999999
GET /books/{isbn} 404

http PUT :9001/books/1234567891 isbn=1234567891 title="Northern Lights" 
author="Lyra Silverstar" price:=12.50
PUT 200

http DELETE :9001/books/1234567891
DELETE 204