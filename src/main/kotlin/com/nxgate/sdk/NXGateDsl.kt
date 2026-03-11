package com.nxgate.sdk

/**
 * Marca classes que fazem parte do DSL de configuracao do NXGATE SDK,
 * prevenindo escopo implicito indevido.
 */
@DslMarker
@Target(AnnotationTarget.CLASS)
annotation class NXGateDsl
