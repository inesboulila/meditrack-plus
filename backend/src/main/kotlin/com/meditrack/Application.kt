package com.meditrack

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class MediTrackApplication

fun main(args: Array<String>) {
    runApplication<MediTrackApplication>(*args)
}
