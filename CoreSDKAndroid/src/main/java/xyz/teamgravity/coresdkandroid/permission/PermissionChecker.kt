package xyz.teamgravity.coresdkandroid.permission

/**
 * Checks which permissions the app has.
 */
interface PermissionChecker {

    /**
     * Checks one permission.
     *
     * @param permission
     * Name of the permission, such as `android.permission.CAMERA`.
     * @return True if the permission is granted, false otherwise.
     */
    fun isGranted(permission: String): Boolean

    /**
     * Checks several permissions at once.
     *
     * @param permissions
     * Names of the permissions, such as `android.permission.CAMERA`.
     * @return True if every permission is granted or the array is empty, false otherwise.
     */
    fun isGrantedAll(permissions: Array<String>): Boolean
}