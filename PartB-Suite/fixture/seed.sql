INSERT INTO library VALUES(1,'SQA Branch','1 Test Road','library@example.org','09170000000');
INSERT INTO publisher VALUES(1,'SQA Press','1 Test Road','09170000000','press@example.org');
INSERT INTO author VALUES(1,'Fixture Author','Synthetic author');
INSERT INTO book(bookID,title,category,pubDate,lang,_status,shelfLocation,pubID,libID) VALUES
(11,'SQA Indigo','Science','2020-01-01','English','available','A1',1,1),
(12,'SQA Coral','Science','2020-01-01','English','available','A2',1,1),
(13,'SQA Amber','Science','2020-01-01','English','loaned','A3',1,1);
INSERT INTO bookauthor VALUES(11,1),(12,1),(13,1);
INSERT INTO users VALUES(1,'readerA','Demo!123','member'),(2,'readerB','Demo!123','member'),(3,'librarianQA','Demo!123','librarian'),(4,'adminQA','Demo!123','admin');
INSERT INTO member VALUES(1,1,'Reader Alpha','09170000001','a@example.org','A','2020-01-01','active'),(2,2,'Reader Beta','09170000002','b@example.org','B','2020-01-01','active');
INSERT INTO staff VALUES(3,3,'Staff Gamma','09170000003','c@example.org','2020-01-01','C'),(4,4,'Staff Delta','09170000004','d@example.org','2020-01-01','D');
INSERT INTO loan(loanID,issueDate,dueDate,memberID,status) VALUES(101,CURDATE(),DATE_ADD(CURDATE(),INTERVAL 7 DAY),1,'pending'),(102,CURDATE(),DATE_ADD(CURDATE(),INTERVAL 7 DAY),2,'pending');
INSERT INTO loanbook VALUES(101,13);
INSERT INTO reservation VALUES(201,1,CURDATE(),'pending'),(202,2,CURDATE(),'pending');
INSERT INTO reservationbook VALUES(201,11),(202,12);
INSERT INTO fine(fineID,staffID,memberID,amount,dateIssued,_status,description,due_date) VALUES(301,3,1,15.75,CURDATE(),'pending','Alpha fine',CURDATE()),(302,3,2,31.50,CURDATE(),'pending','Beta fine',CURDATE());
