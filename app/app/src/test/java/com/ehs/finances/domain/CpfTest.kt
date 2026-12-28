package com.ehs.finances.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CpfTest {
    @Test
    fun `format aplica a máscara pt-BR e limita a 11 dígitos`() {
        assertEquals("529.982.247-25", Cpf.format("52998224725"))
        assertEquals("529.982.247-25", Cpf.format("529.982.247-25"))
        assertEquals("529.982", Cpf.format("529982"))
        assertEquals("529.982.247-25", Cpf.format("529982247259999"))
    }

    @Test
    fun `mask oculta os seis primeiros dígitos`() {
        assertEquals("xxx.xxx.247-25", Cpf.mask("52998224725"))
        assertEquals("xxx.xxx.247-25", Cpf.mask("529.982.247-25"))
        assertEquals("—", Cpf.mask("123"))
    }

    @Test
    fun `normalize mantém apenas dígitos`() {
        assertEquals("52998224725", Cpf.normalize("529.982.247-25"))
        assertEquals("", Cpf.normalize("abc"))
    }

    @Test
    fun `isValid aceita CPF com dígitos verificadores corretos`() {
        assertTrue(Cpf.isValid("52998224725"))
        assertTrue(Cpf.isValid("529.982.247-25"))
        assertTrue(Cpf.isValid("11144477735"))
    }

    @Test
    fun `isValid rejeita tamanho errado, repetidos e verificador inválido`() {
        assertFalse(Cpf.isValid(""))
        assertFalse(Cpf.isValid("5299822472"))
        assertFalse(Cpf.isValid("529982247250"))
        assertFalse(Cpf.isValid("11111111111"))
        assertFalse(Cpf.isValid("52998224724"))
    }
}
