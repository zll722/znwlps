UPDATE t_user SET password='$2b$10$cPe.fbfySq3mlDI1luFiBuEd.Hc6S0r0/rw291qhjbSYbSI4rAdZS' WHERE username='admin';
UPDATE t_user SET password='$2b$10$tkmwtJAgdm0RUAo8FOdsge1TKGt0xVLKVe4CcOGT5R0WTbyb.uOyW' WHERE username='user1';
UPDATE t_user SET password='$2b$10$cvT9/GQjfvTp4Yxh72/zGer034Ew5aZpfMZScWW4GmzmLzn/RgP9C' WHERE username='driver1';
SELECT username, password FROM t_user;
