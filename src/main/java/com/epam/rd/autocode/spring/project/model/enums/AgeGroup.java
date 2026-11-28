package com.epam.rd.autocode.spring.project.model.enums;

/*
 Вікова група, для якої призначена книга.
 Тест AgeGroupModelTest вимагає рівно ці 4 константи.
 У базі зберігається як текст (див. @Enumerated(EnumType.STRING) у класі Book),
 тому значення в sql.sql ('ADULT', 'TEEN' ...) збігаються з іменами констант.
 */
public enum AgeGroup {
    CHILD, TEEN, ADULT, OTHER
}
