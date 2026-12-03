package com.medicare.architecturefixture.application;

import org.springframework.context.ApplicationContext;

/** Deliberate negative fixture, never part of production. */
public class ViolatingUseCase {
    ApplicationContext forbidden;
}
