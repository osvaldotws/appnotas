package com.example.notetakingapp.data.repository

import androidx.lifecycle.LiveData
import com.example.notetakingapp.data.local.CategoryDao
import com.example.notetakingapp.data.model.Category

class CategoryRepository(private val categoryDao: CategoryDao) {

    val allCategories: LiveData<List<Category>> = categoryDao.getAllCategories()

    suspend fun insertCategory(category: Category): Long {
        return categoryDao.insertCategory(category)
    }

    suspend fun updateCategory(category: Category) {
        categoryDao.updateCategory(category)
    }

    suspend fun deleteCategory(category: Category) {
        categoryDao.clearCategoryFromNotes(category.id)
        categoryDao.deleteCategory(category)
    }

    suspend fun deleteCategoryById(categoryId: Long) {
        categoryDao.clearCategoryFromNotes(categoryId)
        categoryDao.deleteCategoryById(categoryId)
    }

    suspend fun getCategoryById(categoryId: Long): Category? {
        return categoryDao.getCategoryById(categoryId)
    }
}
