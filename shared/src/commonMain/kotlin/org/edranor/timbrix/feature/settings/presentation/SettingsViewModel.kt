package org.edranor.timbrix.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.edranor.timbrix.core.utils.deleteImageFile
import org.edranor.timbrix.core.utils.readImageFile
import org.edranor.timbrix.core.utils.writeImageFile
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.feature.catalog.data.ReferenceItemsRepository

import org.edranor.timbrix.feature.catalog.domain.TransformationRulesManager

/**
 * ViewModel managing application settings, specifically image storage preferences
 * and migration between storage types (Database Blob vs Local File).
 *
 * @property settingsRepository Repository for reading and updating user settings.
 * @property repository Repository for retrieving and updating reference items and their images.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: ReferenceItemsRepository,
    private val rulesManager: TransformationRulesManager,
    private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _storageType = MutableStateFlow(settingsRepository.getSetting("image_storage_type", "DATABASE_BLOB"))
    val storageType: StateFlow<String> = _storageType.asStateFlow()

    private val _isMigrating = MutableStateFlow(false)
    val isMigrating: StateFlow<Boolean> = _isMigrating.asStateFlow()

    private val _migrationProgress = MutableStateFlow(0f)
    val migrationProgress: StateFlow<Float> = _migrationProgress.asStateFlow()

    private val _showMigrationCompleteDialog = MutableStateFlow(false)
    val showMigrationCompleteDialog: StateFlow<Boolean> = _showMigrationCompleteDialog.asStateFlow()

    val fontScaleMultiplier: StateFlow<Float> = settingsRepository.fontScaleMultiplier

    fun updateFontScaleMultiplier(scale: Float) {
        settingsRepository.updateFontScaleMultiplier(scale)
    }

    /**
     * Dismisses the migration complete dialog.
     */
    fun dismissMigrationCompleteDialog() {
        _showMigrationCompleteDialog.value = false
    }

    /**
     * Updates the user's preferred image storage type.
     *
     * @param newType The new storage type ("DATABASE_BLOB" or "FILE").
     */
    fun updateStorageType(newType: String) {
        settingsRepository.upsertSetting("image_storage_type", newType)
        _storageType.value = newType
    }

    /**
     * Migrates all images to the specified target storage type.
     * This operation runs in the background and updates [isMigrating] and [migrationProgress].
     *
     * @param targetStorageType The target storage type to migrate all images to.
     */
    fun migrateImages(targetStorageType: String) {
        viewModelScope.launch(dispatcher) {
            _isMigrating.value = true
            _migrationProgress.value = 0f

            try {
                val allImages = repository.getAllReferenceItemImages()
                val total = allImages.size
                if (total == 0) return@launch

                for ((index, image) in allImages.withIndex()) {
                    if (image.storage_type == targetStorageType) {
                        // Already in target storage type
                        _migrationProgress.value = (index + 1) / total.toFloat()
                        continue
                    }

                    try {
                        if (targetStorageType == "FILE") {
                            // Blob -> File
                            val data = image.image_data
                            if (data != null) {
                                writeImageFile(image.id, data)
                                repository.updateReferenceItemImageStorageType(
                                    id = image.id,
                                    storageType = "FILE",
                                    imagePath = image.id,
                                    imageData = null,
                                )
                            }
                        } else if (targetStorageType == "DATABASE_BLOB") {
                            // File -> Blob
                            val path = image.image_path ?: image.id
                            val data = readImageFile(path)
                            if (data != null) {
                                repository.updateReferenceItemImageStorageType(
                                    id = image.id,
                                    storageType = "DATABASE_BLOB",
                                    imagePath = null,
                                    imageData = data,
                                )
                                deleteImageFile(path)
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    _migrationProgress.value = (index + 1) / total.toFloat()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isMigrating.value = false
                _migrationProgress.value = 1f
                _showMigrationCompleteDialog.value = true
            }
        }
    }

    /**
     * Reapplies formatting rules to all items in the database.
     * This iterates through items and updates calculated JSON fields (like Size).
     */
    fun reapplyFormattingRules() {
        viewModelScope.launch(dispatcher) {
            _isMigrating.value = true
            _migrationProgress.value = 0f
            try {
                val rules = rulesManager.getRules()
                repository.reapplyFormattingRules(rules)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isMigrating.value = false
                _migrationProgress.value = 1f
                // We'll reuse the migration complete dialog for now
                _showMigrationCompleteDialog.value = true
            }
        }
    }
}
