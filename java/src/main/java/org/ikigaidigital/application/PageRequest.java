package org.ikigaidigital.application;

/** Zero-based page of deposits ordered by id. */
public record PageRequest(int page, int size) {

  /** Returns the number of deposits before this page. */
  public long offset() {
    return (long) page * size;
  }
}
