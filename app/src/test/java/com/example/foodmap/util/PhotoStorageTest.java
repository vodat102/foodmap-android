package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

public class PhotoStorageTest {

    @Rule
    public final TemporaryFolder filesDir = new TemporaryFolder();

    private PhotoStorage storage;

    @Before
    public void setUp() {
        storage = new PhotoStorage(filesDir.getRoot());
    }

    @Test
    public void prepareDirectory_canBeCalledAgain() {
        assertTrue(storage.prepareDirectory());
        assertTrue(storage.prepareDirectory());
        assertTrue(new File(filesDir.getRoot(), "checkins").isDirectory());
    }

    @Test
    public void newPhotoFile_isUniqueJpgInCheckinsDirectory() {
        File first = storage.newPhotoFile();
        assertEquals(new File(filesDir.getRoot(), "checkins"), first.getParentFile());
        assertTrue(first.getName().endsWith(".jpg"));
        assertNotEquals(first, storage.newPhotoFile());
    }

    @Test
    public void delete_removesPhoto() throws IOException {
        storage.prepareDirectory();
        File photo = storage.newPhotoFile();
        assertTrue(photo.createNewFile());
        assertTrue(storage.delete(photo));
        assertFalse(photo.exists());
    }

    @Test
    public void delete_missingPhoto_returnsFalse() {
        assertFalse(storage.delete(storage.newPhotoFile()));
    }

    @Test
    public void delete_fileOutsideDirectory_isKept() throws IOException {
        File other = filesDir.newFile("foodmap.db");
        assertFalse(storage.delete(other));
        assertTrue(other.exists());
    }
}
