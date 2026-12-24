package com.software.dev.service;

import com.software.dev.entity.EnvVariable;
import com.software.dev.mapper.EnvVariableMapper;
import com.software.dev.service.impl.EnvVariableServiceImpl;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnvVariableServiceImplTest {

    @Mock
    private EnvVariableMapper mapper;

    @Mock
    private StringEncryptor encryptor;

    private EnvVariableServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EnvVariableServiceImpl(mapper, encryptor);
    }

    @Test
    void saveNewEncryptsValueAndNeverStoresPlaintext() {
        EnvVariable form = new EnvVariable();
        form.setVarKey(" API_TOKEN ");
        form.setVarValue("super-secret");
        when(mapper.selectByKey("API_TOKEN")).thenReturn(null);
        when(encryptor.encrypt("super-secret")).thenReturn("CIPHERTEXT");

        assertTrue(service.save(form));

        ArgumentCaptor<EnvVariable> captor = ArgumentCaptor.forClass(EnvVariable.class);
        verify(mapper).insert(captor.capture());
        EnvVariable saved = captor.getValue();
        assertEquals("API_TOKEN", saved.getVarKey());
        assertEquals("CIPHERTEXT", saved.getVarValue());
        assertEquals("CIPHERTEXT", form.getVarValue());
        assertNotNull(saved.getId());
        assertNotNull(saved.getCreateTime());
        assertTrue(saved.getEnabled());
    }

    @Test
    void editWithBlankValueKeepsExistingCiphertext() {
        EnvVariable existing = new EnvVariable();
        existing.setId("id-1");
        existing.setVarKey("API_TOKEN");
        existing.setVarValue("OLD_CIPHER");
        existing.setEnabled(true);
        when(mapper.selectById("id-1")).thenReturn(existing);
        when(mapper.selectByKey("API_TOKEN")).thenReturn(existing);

        EnvVariable form = new EnvVariable();
        form.setId("id-1");
        form.setVarKey("API_TOKEN");
        form.setVarValue("");
        form.setDescription(" updated ");

        assertTrue(service.save(form));

        ArgumentCaptor<EnvVariable> captor = ArgumentCaptor.forClass(EnvVariable.class);
        verify(mapper).update(captor.capture());
        verify(encryptor, never()).encrypt(any());
        EnvVariable saved = captor.getValue();
        assertEquals("OLD_CIPHER", saved.getVarValue());
        assertEquals("updated", saved.getDescription());
        assertEquals(existing.getCreateTime(), saved.getCreateTime());
    }

    @Test
    void editWithNewValueReEncrypts() {
        EnvVariable existing = new EnvVariable();
        existing.setId("id-1");
        existing.setVarKey("KEY");
        existing.setVarValue("OLD_CIPHER");
        when(mapper.selectById("id-1")).thenReturn(existing);
        when(mapper.selectByKey("KEY")).thenReturn(existing);
        when(encryptor.encrypt("new-secret")).thenReturn("NEW_CIPHER");

        EnvVariable form = new EnvVariable();
        form.setId("id-1");
        form.setVarKey("KEY");
        form.setVarValue("new-secret");

        service.save(form);

        ArgumentCaptor<EnvVariable> captor = ArgumentCaptor.forClass(EnvVariable.class);
        verify(mapper).update(captor.capture());
        assertEquals("NEW_CIPHER", captor.getValue().getVarValue());
    }

    @Test
    void rejectsInvalidKeysEmptyValuesAndDuplicateKeys() {
        EnvVariable badKey = new EnvVariable();
        badKey.setVarKey("1BAD-KEY");
        badKey.setVarValue("x");
        assertThrows(IllegalArgumentException.class, () -> service.save(badKey));

        EnvVariable emptyValue = new EnvVariable();
        emptyValue.setVarKey("NEW_KEY");
        emptyValue.setVarValue("");
        assertThrows(IllegalArgumentException.class, () -> service.save(emptyValue));

        EnvVariable other = new EnvVariable();
        other.setId("other-id");
        other.setVarKey("DUP");
        EnvVariable duplicate = new EnvVariable();
        duplicate.setVarKey("DUP");
        duplicate.setVarValue("x");
        when(mapper.selectByKey("DUP")).thenReturn(other);
        assertThrows(IllegalArgumentException.class, () -> service.save(duplicate));

        EnvVariable missing = new EnvVariable();
        missing.setId("missing-id");
        missing.setVarKey("MISSING");
        missing.setVarValue("x");
        when(mapper.selectById("missing-id")).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> service.save(missing));
    }

    @Test
    void resolveEnabledValuesDecryptsAndSkipsFailures() {
        EnvVariable good = new EnvVariable();
        good.setVarKey("TOKEN");
        good.setVarValue("CIPHER1");
        EnvVariable bad = new EnvVariable();
        bad.setVarKey("BROKEN");
        bad.setVarValue("CIPHER2");
        when(mapper.selectAllEnabled()).thenReturn(List.of(good, bad));
        when(encryptor.decrypt("CIPHER1")).thenReturn("plain-token");
        when(encryptor.decrypt("CIPHER2")).thenThrow(new RuntimeException("bad cipher"));

        Map<String, String> values = service.resolveEnabledValues();

        assertEquals(Map.of("TOKEN", "plain-token"), values);
        assertEquals("https://api.example.com?token=plain-token", service.resolve("https://api.example.com?token=${TOKEN}"));
    }

    @Test
    void findAllMaskedNeverExposesCiphertextOrPlaintext() {
        EnvVariable stored = new EnvVariable();
        stored.setId("id-1");
        stored.setVarKey("SECRET");
        stored.setVarValue("CIPHERTEXT");
        stored.setEnabled(true);
        when(mapper.selectAll()).thenReturn(List.of(stored));

        List<EnvVariable> masked = service.findAllMasked();

        assertEquals(1, masked.size());
        assertEquals(EnvVariableServiceImpl.MASK, masked.get(0).getVarValue());
        assertFalse(masked.get(0).getVarValue().contains("CIPHER"));
        assertEquals("CIPHERTEXT", stored.getVarValue());
    }
}
