-- Add a lightweight role field for the Admin MVP.
-- Safe to execute repeatedly. It does not drop tables, truncate tables, or delete data.

SET @role_column_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user'
      AND COLUMN_NAME = 'role'
);

SET @add_role_sql := IF(
    @role_column_exists = 0,
    'ALTER TABLE `user` ADD COLUMN `role` VARCHAR(20) DEFAULT ''user'' COMMENT ''角色：admin管理员，user普通用户''',
    'SELECT ''role column already exists'' AS message'
);

PREPARE add_role_stmt FROM @add_role_sql;
EXECUTE add_role_stmt;
DEALLOCATE PREPARE add_role_stmt;

-- After this script succeeds, manually promote a chosen user when needed:
-- UPDATE `user` SET `role` = 'admin' WHERE `username` = '你的用户名';
