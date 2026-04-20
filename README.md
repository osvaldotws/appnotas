# Note Taking App - Android Application

A comprehensive Android note-taking application built with Kotlin following Material Design guidelines.

## Features

### Core Functionality
- **Create Notes**: Add new notes with title and content
- **Edit Notes**: Modify existing notes with ease
- **Delete Notes**: Remove notes with confirmation dialog
- **Pin Notes**: Pin important notes to keep them at the top

### Organization
- **Categories**: Organize notes into custom categories
- **Tags**: Add multiple tags to notes for better organization
- **Search**: Quick search through all notes by title or content
- **Filter**: Filter notes by category

### Data Persistence
- **Local Storage**: Uses Room database for reliable local data persistence
- **Export**: Export all notes, categories, and tags to JSON format
- **Import**: Import notes from previously exported JSON files

### User Interface
- **Material Design**: Clean, modern UI following Material Design principles
- **Responsive Layout**: Adapts to different screen sizes
- **Intuitive Navigation**: Easy-to-use interface with clear actions
- **Visual Feedback**: Toast messages and confirmations for user actions

## Technical Stack

- **Language**: Kotlin
- **Architecture**: MVVM (Model-View-ViewModel)
- **Database**: Room (SQLite abstraction)
- **UI Components**: Material Design Components
- **Async Operations**: Kotlin Coroutines
- **JSON Processing**: Gson library
- **Dependency Injection**: Manual (ViewModel pattern)

## Project Structure

```
app/src/main/java/com/example/notetakingapp/
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt          # Room database configuration
│   │   ├── NoteDao.kt              # Data Access Object for notes
│   │   ├── CategoryDao.kt          # Data Access Object for categories
│   │   └── TagDao.kt               # Data Access Object for tags
│   ├── model/
│   │   ├── Note.kt                 # Note entity
│   │   ├── Category.kt             # Category entity
│   │   ├── Tag.kt                  # Tag entity
│   │   ├── NoteTagCrossRef.kt      # Many-to-many relationship
│   │   └── NoteWithTags.kt         # Data class with relationships
│   └── repository/
│       ├── NoteRepository.kt       # Repository for notes
│       ├── CategoryRepository.kt   # Repository for categories
│       └── TagRepository.kt        # Repository for tags
├── ui/
│   ├── adapter/
│   │   └── NoteAdapter.kt          # RecyclerView adapter
│   └── viewmodel/
│       └── MainViewModel.kt        # ViewModel for main activity
├── util/
│   └── NoteExportImportHelper.kt   # Export/Import utilities
├── MainActivity.kt                 # Main screen with note list
└── NoteEditorActivity.kt           # Note creation/editing screen
```

## Database Schema

### Notes Table
- id (Primary Key, Auto-generated)
- title (String)
- content (String)
- categoryId (Foreign Key, nullable)
- createdAt (Timestamp)
- updatedAt (Timestamp)
- isPinned (Boolean)
- color (String - hex color code)

### Categories Table
- id (Primary Key, Auto-generated)
- name (String)
- color (String - hex color code)
- createdAt (Timestamp)

### Tags Table
- id (Primary Key, Auto-generated)
- name (String)
- color (String - hex color code)

### Note-Tag Cross Reference Table
- noteId (Foreign Key)
- tagId (Foreign Key)
- Composite Primary Key (noteId, tagId)

## Build Instructions

1. Open the project in Android Studio
2. Sync Gradle files
3. Build the project: `Build > Make Project`
4. Run on an emulator or physical device

### Requirements
- Android Studio Arctic Fox or later
- JDK 17
- Minimum SDK: 24 (Android 7.0)
- Target SDK: 34 (Android 14)

## Usage

### Creating a Note
1. Tap the floating action button (+)
2. Enter title and content
3. Optionally select a category and add tags
4. Toggle pin if needed
5. Tap back arrow or system back to save

### Editing a Note
1. Tap on any note in the list
2. Make your changes
3. Tap back to save

### Deleting a Note
1. Long press on a note
2. Confirm deletion in the dialog

### Managing Categories
1. Open menu (three dots)
2. Select "Manage Categories"
3. Enter category name and tap "Add Category"

### Managing Tags
1. Open menu (three dots)
2. Select "Manage Tags"
3. Enter tag name and tap "Add Tag"

### Exporting Notes
1. Open menu (three dots)
2. Select "Export Notes"
3. Choose location and filename
4. Notes are saved as JSON

### Importing Notes
1. Open menu (three dots)
2. Select "Import Notes"
3. Navigate to previously exported JSON file
4. Notes will be imported into the database

## Export Format

Notes are exported in JSON format with the following structure:

```json
{
  "notes": [...],
  "categories": [...],
  "tags": [...],
  "exportDate": "2026-04-15 10:30:00",
  "version": "1.0"
}
```

## Future Enhancements

Potential features for future versions:
- Dark mode support
- Note sharing
- Rich text formatting
- Image attachments
- Cloud synchronization
- Note templates
- Reminder notifications
- Search within note content
- Sort options (date, title, etc.)
- Archive functionality
- Trash/recycle bin

## License

This project is open source and available for educational purposes.
