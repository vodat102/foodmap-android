package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ResourceTest {

    @Test
    public void loading_hasNoDataAndNoMessage() {
        Resource<String> resource = Resource.loading();

        assertEquals(Resource.Status.LOADING, resource.getStatus());
        assertNull(resource.getData());
        assertEquals(Resource.NO_MESSAGE, resource.getMessageRes());
    }

    @Test
    public void success_keepsData() {
        Resource<String> resource = Resource.success("Bún bò");

        assertEquals(Resource.Status.SUCCESS, resource.getStatus());
        assertEquals("Bún bò", resource.getData());
        assertEquals(Resource.NO_MESSAGE, resource.getMessageRes());
    }

    @Test
    public void error_keepsMessageAndHasNoData() {
        int messageRes = 123;
        Resource<String> resource = Resource.error(messageRes);

        assertEquals(Resource.Status.ERROR, resource.getStatus());
        assertNull(resource.getData());
        assertEquals(messageRes, resource.getMessageRes());
    }
}
